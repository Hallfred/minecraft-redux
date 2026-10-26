// Adapted from ItsBlackGear/VanillaBackport, branch 1.21.1. See THIRD_PARTY_NOTICES.md.
package com.haugen.redux.screen;

import com.haugen.redux.content.ocean.NautilusContent;
import com.haugen.redux.entity.nautilus.AbstractNautilus;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ArmorSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class NautilusInventoryMenu extends AbstractContainerMenu {
    private final Container horseContainer;
    private final Container armorContainer;
    private final AbstractNautilus nautilus;
    public NautilusInventoryMenu(int containerId, Inventory inventory, Container container, AbstractNautilus nautilus) {
        super(NautilusContent.MENU, containerId);
        this.horseContainer = container;
        this.armorContainer = nautilus.getBodyArmorAccess();
        this.nautilus = nautilus;

        container.startOpen(inventory.player);

        this.addSlot(new Slot(container, 0, 8, 18) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.SADDLE) && !this.hasItem() && nautilus.isSaddleable();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public boolean isActive() {
                return nautilus.isSaddleable();
            }
        });

        this.addSlot(new ArmorSlot(this.armorContainer, nautilus, EquipmentSlot.BODY, 0, 8, 36, null) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return nautilus.isBodyArmorItem(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public boolean isActive() {
                return nautilus.canUseSlot(EquipmentSlot.BODY);
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 102 + row * 18 - 18));
            }
        }

        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
    }

    public AbstractNautilus getNautilus() {
        return this.nautilus;
    }

    @Override
    public boolean stillValid(Player player) {
        return !this.nautilus.hasInventoryChanged(this.horseContainer)
                && this.horseContainer.stillValid(player)
                && this.armorContainer.stillValid(player)
                && this.nautilus.isAlive() && this.nautilus.isOwnedBy(player)
                && player.canInteractWithEntity(this.nautilus, 4.0);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= this.slots.size()) return ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index < 2) {
            moved = this.moveItemStackTo(stack, 2, 38, true);
        } else if (this.getSlot(1).mayPlace(stack) && !this.getSlot(1).hasItem()) {
            moved = this.moveItemStackTo(stack, 1, 2, false);
        } else if (this.getSlot(0).mayPlace(stack)) {
            moved = this.moveItemStackTo(stack, 0, 1, false);
        } else if (index < 29) {
            moved = this.moveItemStackTo(stack, 29, 38, false);
        } else {
            moved = this.moveItemStackTo(stack, 2, 29, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.horseContainer.stopOpen(player);
    }
}