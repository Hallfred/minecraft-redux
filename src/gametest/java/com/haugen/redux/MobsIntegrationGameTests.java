package com.haugen.redux;

import com.haugen.redux.entity.CopperGolemEntity;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.phys.AABB;


public class MobsIntegrationGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void vanillaRodBuildsWaxedCopperGolem(GameTestHelper helper) {
        var base = new BlockPos(2, 1, 2);
        helper.setBlock(base, Blocks.WAXED_EXPOSED_COPPER);
        helper.setBlock(base.above(), Blocks.CARVED_PUMPKIN);
        helper.setBlock(base.above(2), Blocks.LIGHTNING_ROD.defaultBlockState()
                .setValue(LightningRodBlock.FACING, Direction.UP));
        var golems = helper.getLevel().getEntitiesOfClass(CopperGolemEntity.class,
                new AABB(helper.absolutePos(base)).inflate(2));
        helper.assertTrue(golems.size() == 1, "A vanilla lightning rod must complete the copper golem pattern");
        helper.assertTrue(golems.getFirst().isWaxed(), "The golem must inherit wax from its copper body");
        helper.assertTrue(golems.getFirst().getOxidationLevel() == WeatheringCopper.WeatherState.EXPOSED,
                "The golem must inherit oxidation from its copper body");
        helper.succeed();
    }

}
