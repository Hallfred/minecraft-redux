package com.haugen.redux.mixin;

import com.haugen.redux.content.enchantment.EnchantingCatalysts;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentMenu.class)
public abstract class DeterministicEnchantingMixin {
    @Shadow @Final private Container enchantSlots;
    @Shadow @Final private ContainerLevelAccess access;
    @Shadow @Final private DataSlot enchantmentSeed;
    @Shadow @Final public int[] costs;
    @Shadow @Final public int[] enchantClue;
    @Shadow @Final public int[] levelClue;

    @Unique private Container redux$catalystContainer;
    @Unique private int redux$catalystSlot = -1;
    @Unique private int redux$enchantmentPower;

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("RETURN"))
    private void redux$addCatalystSlot(int containerId, Inventory inventory, ContainerLevelAccess access,
                                       CallbackInfo ci) {
        EnchantmentMenu menu = (EnchantmentMenu) (Object) this;
        this.redux$catalystContainer = new SimpleContainer(1) {
            @Override
            public void setChanged() {
                super.setChanged();
                menu.slotsChanged(enchantSlots);
            }
        };
        this.redux$catalystSlot = ((AbstractContainerMenuInvoker) (Object) this).redux$addSlot(
                new Slot(this.redux$catalystContainer, 0, 15, 66) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return EnchantingCatalysts.isCatalyst(stack);
            }
        }).index;
    }

    @Inject(method = "slotsChanged", at = @At("HEAD"))
    private void redux$seedOffers(Container container, CallbackInfo ci) {
        if (container != this.enchantSlots) return;
        ItemStack item = this.enchantSlots.getItem(0);
        ItemStack catalyst = this.redux$getCatalyst();
        if (item.isEmpty() || catalyst.isEmpty()) return;

        int seed = 31 * BuiltInRegistries.ITEM.getId(item.getItem())
                + BuiltInRegistries.ITEM.getId(catalyst.getItem());
        seed = 31 * seed + item.getDamageValue();
        seed = 31 * seed + item.getEnchantments().hashCode();
        this.enchantmentSeed.set(seed);
    }

    @Inject(method = "slotsChanged", at = @At("RETURN"))
    private void redux$updateOffers(Container container, CallbackInfo ci) {
        if (container != this.enchantSlots) return;
        ItemStack item = this.enchantSlots.getItem(0);
        ItemStack catalyst = this.redux$getCatalyst();
        if (item.isEmpty() || catalyst.isEmpty()) {
            this.redux$clearOffers();
            return;
        }

        this.redux$enchantmentPower = this.costs[2];
        this.access.execute((level, pos) -> {
            RegistryAccess registryAccess = level.registryAccess();
            for (int offer = 0; offer < this.costs.length; offer++) {
                if (this.costs[offer] <= 0) {
                    this.enchantClue[offer] = -1;
                    this.levelClue[offer] = -1;
                    continue;
                }
                var result = EnchantingCatalysts.getOffer(registryAccess, item, catalyst, offer,
                        this.redux$enchantmentPower);
                if (result.isEmpty()) {
                    this.costs[offer] = 0;
                    this.enchantClue[offer] = -1;
                    this.levelClue[offer] = -1;
                } else {
                    EnchantmentInstance enchantment = result.get();
                    this.enchantClue[offer] = registryAccess.registryOrThrow(Registries.ENCHANTMENT)
                            .getId(enchantment.enchantment.value());
                    this.levelClue[offer] = enchantment.level;
                }
            }
        });
    }

    @Inject(method = "getEnchantmentList", at = @At("HEAD"), cancellable = true)
    private void redux$makeOfferDeterministic(RegistryAccess registryAccess, ItemStack item, int offer, int power,
                                               CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
        var result = EnchantingCatalysts.getOffer(registryAccess, item, this.redux$getCatalyst(), offer,
                this.redux$enchantmentPower);
        cir.setReturnValue(result.<List<EnchantmentInstance>>map(List::of).orElseGet(List::of));
    }

    @Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
    private void redux$applyDeterministicOffer(Player player, int offer, CallbackInfoReturnable<Boolean> cir) {
        if (offer < 0 || offer > 2) return;
        if (player.level().isClientSide()) {
            cir.setReturnValue(true);
            return;
        }

        ItemStack item = this.enchantSlots.getItem(0);
        ItemStack lapis = this.enchantSlots.getItem(1);
        ItemStack catalyst = this.redux$getCatalyst();
        if (this.costs[offer] <= 0 || lapis.isEmpty() || item.isEmpty() || catalyst.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }

        var result = EnchantingCatalysts.getOffer(player.registryAccess(), item, catalyst, offer,
                this.redux$enchantmentPower);
        if (result.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }

        EnchantmentInstance enchantment = result.get();
        ItemStack enchantedItem = item;
        if (item.is(Items.BOOK)) {
            ItemStack enchantedBook = net.minecraft.world.item.EnchantedBookItem.createForEnchantment(enchantment);
            enchantedItem = enchantedBook;
            item.shrink(1);
            if (item.isEmpty()) {
                this.enchantSlots.setItem(0, enchantedBook);
            } else {
                this.enchantSlots.setChanged();
                player.getInventory().placeItemBackInInventory(enchantedBook);
            }
        } else {
            item.enchant(enchantment.enchantment, enchantment.level);
            this.enchantSlots.setChanged();
        }

        lapis.shrink(1);
        this.enchantSlots.setChanged();
        catalyst.shrink(1);
        this.redux$catalystContainer.setChanged();
        player.awardStat(Stats.ENCHANT_ITEM);
        ((EnchantmentMenu) (Object) this).broadcastChanges();
        cir.setReturnValue(true);
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void redux$quickMoveCatalyst(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (this.redux$catalystSlot < 0) return;
        if (index == this.redux$catalystSlot) {
            Slot slot = ((EnchantmentMenu) (Object) this).getSlot(index);
            if (!slot.hasItem()) return;
            ItemStack stack = slot.getItem();
            ItemStack original = stack.copy();
            if (!((AbstractContainerMenuInvoker) (Object) this)
                    .redux$moveItemStackTo(stack, 2, this.redux$catalystSlot, false)) return;
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
            else slot.setChanged();
            slot.onQuickCraft(stack, original);
            cir.setReturnValue(original);
            return;
        }

        if (index >= 2 && index < this.redux$catalystSlot) {
            Slot source = ((EnchantmentMenu) (Object) this).getSlot(index);
            Slot catalyst = ((EnchantmentMenu) (Object) this).getSlot(this.redux$catalystSlot);
            if (!source.hasItem() || !catalyst.mayPlace(source.getItem()) || !catalyst.getItem().isEmpty()) return;
            ItemStack stack = source.getItem();
            ItemStack original = stack.copy();
            if (!((AbstractContainerMenuInvoker) (Object) this)
                    .redux$moveItemStackTo(stack, this.redux$catalystSlot, this.redux$catalystSlot + 1, false)) return;
            if (stack.isEmpty()) source.set(ItemStack.EMPTY);
            else source.setChanged();
            source.onQuickCraft(stack, original);
            cir.setReturnValue(original);
        }
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void redux$returnCatalyst(Player player, CallbackInfo ci) {
        if (player.level().isClientSide() || this.redux$catalystContainer == null) return;
        ItemStack catalyst = this.redux$catalystContainer.removeItemNoUpdate(0);
        if (!catalyst.isEmpty()) player.getInventory().placeItemBackInInventory(catalyst);
    }

    @Unique
    private ItemStack redux$getCatalyst() {
        return this.redux$catalystContainer == null ? ItemStack.EMPTY : this.redux$catalystContainer.getItem(0);
    }

    @Unique
    private void redux$clearOffers() {
        this.redux$enchantmentPower = 0;
        Arrays.fill(this.costs, 0);
        Arrays.fill(this.enchantClue, -1);
        Arrays.fill(this.levelClue, -1);
    }
}