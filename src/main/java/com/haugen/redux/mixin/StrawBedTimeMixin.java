package com.haugen.redux.mixin;

import com.haugen.redux.content.drop.DropBlocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.players.SleepStatus;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ServerLevel.class)
abstract class StrawBedTimeMixin {
    @Unique private static final long MIDNIGHT = 18_000L;
    @Unique private static final long SUNSET = 12_000L;

    @Shadow @Final private SleepStatus sleepStatus;

    @ModifyArg(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;setDayTime(J)V"))
    private long redux$limitStrawBedSleep(long morning) {
        ServerLevel level = (ServerLevel) (Object) this;
        int percentage = level.getGameRules().getInt(GameRules.RULE_PLAYERS_SLEEPING_PERCENTAGE);
        int permanentSleepers = 0;
        for (var player : level.players()) {
            if (player.isSleepingLongEnough() && player.getSleepingPos()
                    .filter(pos -> !level.getBlockState(pos).is(DropBlocks.STRAW_BED)).isPresent()) {
                permanentSleepers++;
            }
        }
        if (permanentSleepers >= sleepStatus.sleepersNeeded(percentage)) return morning;

        long now = level.getDayTime();
        long timeOfDay = Math.floorMod(now, Level.TICKS_PER_DAY);
        return timeOfDay >= SUNSET && timeOfDay < MIDNIGHT ? now + MIDNIGHT - timeOfDay : now;
    }
}
