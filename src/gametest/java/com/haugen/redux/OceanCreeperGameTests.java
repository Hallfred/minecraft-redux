package com.haugen.redux;

import com.haugen.redux.registry.ReduxEntities;
import com.haugen.redux.entity.custom.PufferfishCreeper;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;

public class OceanCreeperGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void puffChangesHitboxAndVariantSurvivesLoading(GameTestHelper helper) {
        PufferfishCreeper mob = helper.spawn(ReduxEntities.OCEAN_CREEPER, new BlockPos(2, 2, 2));
        float smallWidth = mob.getBbWidth();
        mob.setPuffState(2);
        helper.assertTrue(mob.getBbWidth() > smallWidth, "Inflating must update the collision box");
        mob.setVariant(PufferfishCreeper.Variant.BROWN);
        CompoundTag tag = new CompoundTag();
        mob.saveWithoutId(tag);
        PufferfishCreeper restored = ReduxEntities.OCEAN_CREEPER.create(helper.getLevel());
        restored.load(tag);
        helper.assertTrue(restored.getVariant() == PufferfishCreeper.Variant.BROWN, "Variant must survive loading");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void inflatedAttackPoisonsAndCannotIgnite(GameTestHelper helper) {
        PufferfishCreeper mob = helper.spawn(ReduxEntities.OCEAN_CREEPER, new BlockPos(2, 2, 2));
        var target = helper.spawn(EntityType.COW, new BlockPos(3, 2, 2));
        mob.setPuffState(2);
        helper.assertTrue(mob.doHurtTarget(target), "Attack must damage a target");
        helper.assertTrue(target.hasEffect(MobEffects.POISON), "Inflated attacks must poison");
        mob.ignite();
        helper.assertTrue(!mob.isIgnited() && !mob.canSwell(), "Ocean Creepers must fight without igniting");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 80)
    public void breathesUnderwater(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) for (int y = 1; y < 5; y++) for (int z = 0; z < 5; z++) {
            helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
        }
        PufferfishCreeper mob = helper.spawn(ReduxEntities.OCEAN_CREEPER, new BlockPos(2, 2, 2));
        mob.setNoAi(true);
        mob.setAirSupply(1);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(mob.isAlive() && mob.getHealth() == 16 && mob.getAirSupply() == 300,
                    "Ocean Creeper must survive submerged with its own attributes");
            helper.succeed();
        });
    }
}
