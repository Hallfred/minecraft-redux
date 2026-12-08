package com.haugen.redux.mixin;

import com.haugen.redux.content.enchantment.EnchantingCatalysts;
import com.haugen.redux.item.TarnishedEquipment;
import com.haugen.redux.registry.ReduxDataComponents;
import com.haugen.redux.screen.AnvilRepairMenuAccess;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AnvilMenu.class)
public abstract class AnvilRepairMixin implements AnvilRepairMenuAccess {
    @Shadow @Final private DataSlot cost;
    @Shadow private int repairItemCountCost;
    @Shadow @Nullable private String itemName;

    @Unique private Container redux$feeContainer;
    @Unique private int redux$feeSlotIndex = -1;

    @Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
    private void redux$restoreTarnishedEquipment(CallbackInfo ci) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        ItemStack input = menu.getSlot(AnvilMenu.INPUT_SLOT).getItem();
        ItemStack material = menu.getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem();
        if (input.getCount() != 1 || !TarnishedEquipment.isTarnished(input) || material.isEmpty()
                || !input.getItem().isValidRepairItem(input, material)) return;

        ItemStack restored = input.copy();
        restored.remove(ReduxDataComponents.TARNISHED);
        restored.remove(DataComponents.REPAIR_COST);
        if (this.itemName != null && !this.itemName.equals(input.getHoverName().getString())) {
            if (StringUtil.isBlank(this.itemName)) restored.remove(DataComponents.CUSTOM_NAME);
            else restored.set(DataComponents.CUSTOM_NAME, Component.literal(this.itemName));
        }
        this.repairItemCountCost = 1;
        this.cost.set(1);
        menu.getSlot(AnvilMenu.RESULT_SLOT).set(restored);
        menu.broadcastChanges();
        ci.cancel();
    }

    @ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentsForCrafting(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/enchantment/ItemEnchantments;",
            ordinal = 1))
    private ItemEnchantments redux$excludeMendingTransfer(ItemEnchantments additions) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        if (!EnchantingCatalysts.mayEnchant(menu.getSlot(AnvilMenu.INPUT_SLOT).getItem())) return ItemEnchantments.EMPTY;
        if (additions.keySet().stream().noneMatch(holder -> holder.is(Enchantments.MENDING))) return additions;
        var filtered = new ItemEnchantments.Mutable(additions);
        filtered.removeIf(holder -> holder.is(Enchantments.MENDING));
        return filtered.toImmutable();
    }

    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;getMaxLevel()I"))
    private int redux$allowQuartzTransfers(Enchantment enchantment, Operation<Integer> original,
            @Local ItemEnchantments.Mutable current, @Local Object2IntMap.Entry<Holder<Enchantment>> donor) {
        int highestInput = Math.max(current.getLevel(donor.getKey()), donor.getIntValue());
        return Math.max(original.call(enchantment), Math.min(highestInput, EnchantingCatalysts.extendedCap(donor.getKey())));
    }

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
            at = @At("RETURN"))
    private void redux$addFeeSlot(int containerId, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        this.redux$feeContainer = new SimpleContainer(1) {
            @Override
            public void setChanged() {
                super.setChanged();
                menu.createResult();
                menu.broadcastChanges();
            }
        };
        Slot feeSlot = ((AbstractContainerMenuInvoker) (Object) this).redux$addSlot(
                new Slot(this.redux$feeContainer, 0, 8, 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return stack.is(Items.IRON_INGOT);
                    }

                    @Override
                    public int getMaxStackSize() {
                        return 1;
                    }
                });
        this.redux$feeSlotIndex = feeSlot.index;
    }

    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object redux$ignorePriorWork(ItemStack stack, DataComponentType<?> component, Object fallback, Operation<Object> original) {
        return component == DataComponents.REPAIR_COST ? 0 : original.call(stack, component, fallback);
    }

    @ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/DataSlot;get()I"))
    private int redux$ignoreVanillaCostLimit(int ignored) {
        // Both reads inside createResult are for the old level cap.
        return 0;
    }

    @Inject(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/AnvilMenu;broadcastChanges()V"))
    private void redux$setMaterialPrice(CallbackInfo ci) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        Slot output = menu.getSlot(AnvilMenu.RESULT_SLOT);
        ItemStack result = output.getItem();
        if (!result.isEmpty()) {
            result.remove(DataComponents.REPAIR_COST);
            ItemStack input = menu.getSlot(AnvilMenu.INPUT_SLOT).getItem();
            ItemStack additional = menu.getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem();
            if (input.is(additional.getItem())) TarnishedEquipment.carryTarnish(result, input, additional);
            boolean enchantmentsChanged = !EnchantmentHelper.getEnchantmentsForCrafting(result)
                    .equals(EnchantmentHelper.getEnchantmentsForCrafting(input));
            boolean unusedBook = additional.has(DataComponents.STORED_ENCHANTMENTS)
                    && !enchantmentsChanged;
            if (unusedBook || result.getCount() > 1 && enchantmentsChanged) {
                output.set(ItemStack.EMPTY);
            } else {
                ItemStack comparison = input.copy();
                comparison.remove(DataComponents.REPAIR_COST);
                if (ItemStack.isSameItemSameComponents(comparison, result)) output.set(ItemStack.EMPTY);
            }
        }
        this.cost.set(output.hasItem() ? 1 : 0);
    }

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void redux$requireIron(Player player, boolean hasResult, CallbackInfoReturnable<Boolean> callback) {
        callback.setReturnValue(hasResult && this.cost.get() > 0
                && (player.hasInfiniteMaterials() || this.redux$feeContainer.getItem(0).is(Items.IRON_INGOT)));
    }

    @WrapOperation(method = "onTake", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;giveExperienceLevels(I)V"))
    private void redux$chargeIron(Player player, int ignoredLevels, Operation<Void> original) {
        if (!player.level().isClientSide()) this.redux$feeContainer.removeItemNoUpdate(0);
    }

    @Override
    @Unique
    public Container redux$feeContainer() {
        return this.redux$feeContainer;
    }

    @Override
    @Unique
    public int redux$feeSlotIndex() {
        return this.redux$feeSlotIndex;
    }

}
