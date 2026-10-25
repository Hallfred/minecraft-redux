package com.haugen.redux.mixin;

import com.haugen.redux.content.ocean.ZombieNautilusSpawning;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Drowned.class)
public class DrownedNautilusMixin {
    @Inject(method = "finalizeSpawn", at = @At("RETURN"))
    private void redux$spawnNautilus(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                     SpawnGroupData data, CallbackInfoReturnable<SpawnGroupData> cir) {
        ZombieNautilusSpawning.trySpawnMount((Drowned) (Object) this, level, difficulty, reason);
    }
}
