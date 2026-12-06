package com.haugen.redux.mixin.mobs;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.HashSet;
import java.util.Set;

@Mixin(PoiTypes.class)
public final class PointOfInterestTypesMixin {
    @WrapOperation(method = "bootstrap", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/village/poi/PoiTypes;getBlockStates(Lnet/minecraft/world/level/block/Block;)Ljava/util/Set;"))
    private static Set<BlockState> redux$useFurnacesForButchers(Block block, Operation<Set<BlockState>> original) {
        Set<BlockState> states = original.call(block);
        if (block != Blocks.SMOKER) return states;

        Set<BlockState> butcherStates = new HashSet<>(states);
        butcherStates.addAll(Blocks.FURNACE.getStateDefinition().getPossibleStates());
        return Set.copyOf(butcherStates);
    }

    @ModifyVariable(
            method = "register",
            ordinal = 0,
            at = @At(
                    value = "LOAD"
            )
    )
    private static PoiType friendsandfoes_modifyBeehivePointOfInterest(
            PoiType pointOfInterestType,
            Registry<PoiType> registry,
            ResourceKey<PoiType> key,
            Set<BlockState> states,
            int searchDistance
    ) {
        if (key != PoiTypes.BEEHIVE) {
            return pointOfInterestType;
        }

        int ticketCount = 1;

        return new PoiType(
                pointOfInterestType.matchingStates(),
                ticketCount,
                pointOfInterestType.validRange()
        );
    }
}
