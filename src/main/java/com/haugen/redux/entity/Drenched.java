package com.haugen.redux.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

public final class Drenched extends Drowned {
    public Drenched(EntityType<? extends Drenched> type, Level level) {
        super(type, level);
    }

    public static boolean checkSpawnRules(EntityType<Drenched> type, ServerLevelAccessor level,
                                          MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL
                && (MobSpawnType.isSpawner(reason) || level.getFluidState(pos.below()).is(FluidTags.WATER))
                && (MobSpawnType.ignoresLightRequirements(reason) || isDarkEnoughToSpawn(level, pos, random));
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        // Drenched use the drowned's swimming and melee goals.
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData group) {
        boolean emptyOffhand = getOffhandItem().isEmpty();
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group);
        if (emptyOffhand && getOffhandItem().is(Items.NAUTILUS_SHELL)) {
            setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
        return result;
    }
}
