package com.haugen.redux.mixin;

import com.haugen.redux.content.enchantment.EnchantingCatalysts;
import net.minecraft.advancements.CriteriaTriggers;
import java.util.Arrays;
import java.util.Optional;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnchantingTableBlock;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentMenu.class)
public abstract class DeterministicEnchantingMixin extends AbstractContainerMenu {
    @Shadow @Final private Container enchantSlots;
    @Shadow @Final private ContainerLevelAccess access;
    @Shadow @Final private DataSlot enchantmentSeed;
    @Shadow @Final public int[] costs;
    @Shadow @Final public int[] enchantClue;
    @Shadow @Final public int[] levelClue;

    @Unique private Container redux$catalystContainer;
    @Unique private int redux$catalystSlot = -1;
    @Unique private int redux$lastShelfCount = -1;
    @Unique private boolean redux$offersDirty = true;

    protected DeterministicEnchantingMixin(MenuType<?> type, int containerId) {
        super(type, containerId);
    }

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

    @Inject(method = "slotsChanged", at = @At("HEAD"), cancellable = true)
    private void redux$updateOffers(Container container, CallbackInfo ci) {
        if (container != this.enchantSlots) return;
        this.redux$offersDirty = true;
        ci.cancel();
        this.broadcastChanges();
    }

    @Override
    public void broadcastChanges() {
        this.access.execute((level, pos) -> {
            var item = this.enchantSlots.getItem(0);
            var medium = this.enchantSlots.getItem(1);
            var catalyst = this.redux$getCatalyst();
            boolean hasInputs = EnchantingCatalysts.mayEnchant(item) && item.getCount() == 1
                    && !catalyst.isEmpty() && EnchantingCatalysts.isMedium(medium);
            int shelves = hasInputs ? redux$bookshelves(level, pos) : -1;
            if (!this.redux$offersDirty && shelves == this.redux$lastShelfCount) return;

            this.redux$lastShelfCount = shelves;
            this.redux$offersDirty = false;
            Arrays.fill(this.costs, 0);
            Arrays.fill(this.enchantClue, -1);
            Arrays.fill(this.levelClue, -1);
            if (hasInputs) {
                this.enchantmentSeed.set(31 * BuiltInRegistries.ITEM.getId(item.getItem())
                        + BuiltInRegistries.ITEM.getId(catalyst.getItem()));
                var registry = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
                for (int row = 0; row < this.costs.length; row++) {
                    var offer = EnchantingCatalysts.getOffer(level.registryAccess(), item, catalyst, medium, row, shelves);
                    if (offer.isEmpty()) continue;
                    var enchantment = offer.get();
                    this.costs[row] = enchantment.level;
                    this.enchantClue[row] = registry.getId(enchantment.enchantment.value());
                    this.levelClue[row] = enchantment.level;
                }
            }
        });
        super.broadcastChanges();
    }

    @Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
    private void redux$applyDeterministicOffer(Player player, int row, CallbackInfoReturnable<Boolean> cir) {
        var menu = (EnchantmentMenu) (Object) this;
        if (row < 0 || row >= this.costs.length || this.costs[row] <= 0) {
            cir.setReturnValue(false);
            return;
        }
        if (player.level().isClientSide()) {
            cir.setReturnValue(true);
            return;
        }

        var item = this.enchantSlots.getItem(0);
        var medium = this.enchantSlots.getItem(1);
        var catalyst = this.redux$getCatalyst();
        Optional<EnchantmentInstance> result = this.access.evaluate((level, pos) ->
                EnchantingCatalysts.getOffer(level.registryAccess(), item, catalyst, medium, row, redux$bookshelves(level, pos)),
                Optional.empty());
        var registry = player.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        if (!menu.stillValid(player) || result.isEmpty() || result.get().level != this.levelClue[row]
                || registry.getId(result.get().enchantment.value()) != this.enchantClue[row]) {
            menu.slotsChanged(this.enchantSlots);
            cir.setReturnValue(false);
            return;
        }

        var enchantment = result.get();
        var output = item.is(Items.BOOK) ? item.transmuteCopy(Items.ENCHANTED_BOOK) : item.copy();
        var enchantments = new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(item));
        enchantments.set(enchantment.enchantment, enchantment.level);
        EnchantmentHelper.setEnchantments(output, enchantments.toImmutable());
        medium.shrink(1);
        catalyst.shrink(1);
        this.enchantSlots.setItem(0, output);
        player.awardStat(Stats.ENCHANT_ITEM);
        if (player instanceof ServerPlayer serverPlayer) CriteriaTriggers.ENCHANTED_ITEM.trigger(serverPlayer, output, 1);
        this.access.execute((level, pos) -> level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE,
                SoundSource.BLOCKS, 1.0F, level.random.nextFloat() * 0.1F + 0.9F));
        cir.setReturnValue(true);
    }

    @Unique
    private static int redux$bookshelves(Level level, BlockPos pos) {
        int shelves = 0;
        for (var offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            if (EnchantingTableBlock.isValidBookShelf(level, pos, offset)) shelves++;
        }
        return Math.min(shelves, 15);
    }

    @WrapOperation(method = "quickMoveStack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean redux$quickMoveMedium(ItemStack stack, Item lapis, Operation<Boolean> original) {
        return EnchantingCatalysts.isMedium(stack);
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
        this.clearContainer(player, this.redux$catalystContainer);
    }

    @Unique
    private ItemStack redux$getCatalyst() {
        return this.redux$catalystContainer == null ? ItemStack.EMPTY : this.redux$catalystContainer.getItem(0);
    }

}
