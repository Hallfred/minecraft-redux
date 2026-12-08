package com.haugen.redux.mixin;

import com.haugen.redux.screen.AnvilRepairMenuAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemCombinerMenu.class)
public abstract class ItemCombinerMenuFeeMixin extends AbstractContainerMenu {
    protected ItemCombinerMenuFeeMixin(MenuType<?> type, int containerId) {
        super(type, containerId);
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void redux$quickMoveFee(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (!((Object) this instanceof AnvilRepairMenuAccess feeMenu)) return;

        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        int feeSlotIndex = feeMenu.redux$feeSlotIndex();
        if (index < 0 || index >= menu.slots.size()) return;
        Slot slot = menu.getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index == feeSlotIndex) {
            moved = ((AbstractContainerMenuInvoker) menu).redux$moveItemStackTo(
                    stack, ((ItemCombinerMenu) menu).getResultSlot() + 1, feeSlotIndex, true);
        } else if (index > ((ItemCombinerMenu) menu).getResultSlot() && index < feeSlotIndex && stack.is(Items.IRON_INGOT)
                && feeMenu.redux$feeContainer().getItem(0).isEmpty()) {
            moved = ((AbstractContainerMenuInvoker) menu).redux$moveItemStackTo(
                    stack, feeSlotIndex, feeSlotIndex + 1, false);
        } else {
            return;
        }

        if (!moved) return;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        cir.setReturnValue(original);
    }

    @Inject(method = "removed", at = @At("RETURN"))
    private void redux$returnFee(Player player, CallbackInfo ci) {
        if (!((Object) this instanceof AnvilRepairMenuAccess feeMenu)) return;
        if (player.level().isClientSide) return;
        this.clearContainer(player, feeMenu.redux$feeContainer());
    }
}
