package com.haugen.redux.mixin;

import com.haugen.redux.content.village.VillageProperty;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlayerGameMode.class)
abstract class VillagePropertyBreakMixin {
    @Shadow @Final protected ServerPlayer player;

    @WrapOperation(method = "destroyBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
    private boolean redux$trackBrokenVillageContainer(ServerLevel level, BlockPos pos, boolean moving,
                                                       Operation<Boolean> original) {
        if (player.isCreative() || !(level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity container)
                || !(container instanceof VillageProperty.Source source)) {
            return original.call(level, pos, moving);
        }
        if (VillageProperty.isVillageLoot(container.getLootTable())) container.unpackLootTable(null);
        var witness = VillageProperty.count(container, source.redux$propertyId()) > 0
                ? VillageProperty.findWitness(player, container) : null;
        boolean removed = original.call(level, pos, moving);
        if (removed) VillageProperty.recordTheft(player, witness);
        return removed;
    }
}
