package com.haugen.redux.mixin.mobs;

import com.haugen.redux.content.village.NaturalRaidStarter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Raider.class)
abstract class PatrolRaidMixin {
    @Inject(method = "aiStep", at = @At("TAIL"))
    private void redux$checkPatrolApproach(CallbackInfo ci) {
        Raider leader = (Raider) (Object) this;
        if (!(leader.level() instanceof ServerLevel level) || leader.tickCount % 200 != 0
                || !leader.isAlive() || !leader.isPatrolLeader() || !leader.hasPatrolTarget()
                || leader.getCurrentRaid() != null || level.getDifficulty() == Difficulty.PEACEFUL
                || !level.dimensionType().hasRaids() || level.getGameRules().getBoolean(GameRules.RULE_DISABLE_RAIDS)
                || !level.isVillage(leader.blockPosition())) return;

        level.getPoiManager().findClosest(poi -> poi.is(PoiTypes.MEETING), level::isPositionEntityTicking,
                leader.blockPosition(), 48, PoiManager.Occupancy.ANY).ifPresent(settlement ->
                ((NaturalRaidStarter) level.getRaids()).redux$startRegionalRaid(settlement));
    }
}
