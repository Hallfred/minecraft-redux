package com.haugen.redux.mixin;

import com.haugen.redux.screen.AnvilRepairMenuAccess;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilRepairMixin implements AnvilRepairMenuAccess {
    @Shadow @Final private DataSlot cost;
    @Shadow private int repairItemCountCost;

    @Unique private Container redux$feeContainer;
    @Unique private int redux$feeSlotIndex = -1;
    @Unique private boolean redux$takeRepairFee;

    @ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentsForCrafting(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/enchantment/ItemEnchantments;",
            ordinal = 1))
    private ItemEnchantments redux$excludeMendingTransfer(ItemEnchantments additions) {
        if (additions.keySet().stream().noneMatch(holder -> holder.is(Enchantments.MENDING))) return additions;
        var filtered = new ItemEnchantments.Mutable(additions);
        filtered.removeIf(holder -> holder.is(Enchantments.MENDING));
        return filtered.toImmutable();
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
        menu.slots.remove(feeSlot);
        menu.slots.add(3, feeSlot);
        for (int index = 0; index < menu.slots.size(); index++) {
            menu.slots.get(index).index = index;
        }
        this.redux$feeSlotIndex = 3;
    }

    @WrapMethod(method = "createResult")
    private void redux$applyRepairPolicy(Operation<Void> original) {
        original.call();
        if (this.repairItemCountCost <= 0) return;

        AnvilMenu menu = (AnvilMenu) (Object) this;
        ItemStack firstInput = menu.getSlot(AnvilMenu.INPUT_SLOT).getItem();
        ItemStack secondInput = menu.getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem();
        int firstRepairCost = firstInput.getOrDefault(DataComponents.REPAIR_COST, 0);
        int secondRepairCost = secondInput.getOrDefault(DataComponents.REPAIR_COST, 0);
        if (firstRepairCost > 0 || secondRepairCost > 0) {
            firstInput.set(DataComponents.REPAIR_COST, 0);
            secondInput.set(DataComponents.REPAIR_COST, 0);
            try {
                original.call();
            } finally {
                redux$restoreRepairCost(firstInput, firstRepairCost);
                redux$restoreRepairCost(secondInput, secondRepairCost);
            }
        }

        if (this.repairItemCountCost <= 0) return;
        Slot resultSlot = menu.getSlot(AnvilMenu.RESULT_SLOT);
        ItemStack result = resultSlot.getItem();
        if (!result.isEmpty()) {
            result.remove(DataComponents.REPAIR_COST);
            if (!this.redux$feeContainer.getItem(0).is(Items.IRON_INGOT)) {
                resultSlot.set(ItemStack.EMPTY);
            }
        }
        this.cost.set(0);
        menu.broadcastChanges();
    }

    @Inject(method = "onTake", at = @At("HEAD"))
    private void redux$rememberRepairFee(Player player, ItemStack stack, CallbackInfo ci) {
        this.redux$takeRepairFee = this.repairItemCountCost > 0;
    }

    @Inject(method = "onTake", at = @At("RETURN"))
    private void redux$consumeRepairFee(Player player, ItemStack stack, CallbackInfo ci) {
        if (!this.redux$takeRepairFee) return;
        ItemStack fee = this.redux$feeContainer.getItem(0);
        if (fee.is(Items.IRON_INGOT)) {
            fee.shrink(1);
            if (fee.isEmpty()) this.redux$feeContainer.setItem(0, ItemStack.EMPTY);
            else this.redux$feeContainer.setChanged();
        }
        this.redux$takeRepairFee = false;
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

    @Unique
    private static void redux$restoreRepairCost(ItemStack stack, int repairCost) {
        if (repairCost == 0) stack.remove(DataComponents.REPAIR_COST);
        else stack.set(DataComponents.REPAIR_COST, repairCost);
    }
}
