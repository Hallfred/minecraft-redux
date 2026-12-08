package com.haugen.redux.mixin;

import com.haugen.redux.content.village.VillageProperty;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;

@Mixin(AbstractContainerMenu.class)
abstract class VillagePropertyMenuMixin {
    @WrapMethod(method = "clicked")
    private void redux$trackVillageLoot(int slot, int button, ClickType type, Player player, Operation<Void> original) {
        if (!(player instanceof ServerPlayer serverPlayer) || !((Object) this instanceof ChestMenu menu)) {
            original.call(slot, button, type, player);
            return;
        }

        Container contents = menu.getContainer();
        List<Container> sources;
        if (contents instanceof CompoundContainerAccessor doubleChest) {
            var first = doubleChest.redux$first();
            var second = doubleChest.redux$second();
            if (!redux$isVillageSource(first) && !redux$isVillageSource(second)) {
                original.call(slot, button, type, player);
                return;
            }
            sources = List.of(first, second);
        } else if (redux$isVillageSource(contents)) {
            sources = List.of(contents);
        } else {
            original.call(slot, button, type, player);
            return;
        }
        int[] protectedCounts = new int[sources.size()];
        for (int i = 0; i < sources.size(); i++) {
            if (sources.get(i) instanceof VillageProperty.Source source) {
                protectedCounts[i] = VillageProperty.count(contents, source.redux$propertyId());
            }
        }

        original.call(slot, button, type, player);
        VillageProperty.clearMark(menu.getCarried());
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) VillageProperty.clearMark(inventory.getItem(i));
        if (player.isCreative() || player.isSpectator()) return;
        for (int i = 0; i < sources.size(); i++) {
            if (protectedCounts[i] > 0 && sources.get(i) instanceof VillageProperty.Source source
                    && VillageProperty.count(contents, source.redux$propertyId()) < protectedCounts[i]
                    && sources.get(i) instanceof BlockEntity blockEntity) {
                var witness = VillageProperty.findWitness(serverPlayer, blockEntity);
                if (witness != null) {
                    VillageProperty.recordTheft(serverPlayer, witness);
                    break;
                }
            }
        }
    }

    @Unique
    private static boolean redux$isVillageSource(Container container) {
        return container instanceof VillageProperty.Source source && source.redux$propertyId() != null;
    }
}
