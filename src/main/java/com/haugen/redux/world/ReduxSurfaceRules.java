package com.haugen.redux.world;

import com.haugen.redux.registry.ReduxBiomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import static net.minecraft.world.level.levelgen.SurfaceRules.*;

/** Biome-local surface rules serialized into each supported Overworld noise preset. */
public final class ReduxSurfaceRules {
    private static RuleSource state(Block block) { return SurfaceRules.state(block.defaultBlockState()); }
    public static RuleSource makeRules() {
        var wet = isBiome(ReduxBiomes.MARSH, ReduxBiomes.BAMBOO_WETLANDS, ReduxBiomes.TROPICAL_BASIN);
        var dunes = isBiome(ReduxBiomes.BLOOMING_DUNES);
        var sand = isBiome(ReduxBiomes.TROPICAL_SHORES);
        var scorched = isBiome(ReduxBiomes.SCORCHED_DUNES);
        var cliffs = isBiome(ReduxBiomes.WHITE_CLIFFS);
        var alpine = isBiome(ReduxBiomes.ALPINE_CLEARINGS, ReduxBiomes.ALPINE_HIGHLANDS);
        return ifTrue(abovePreliminarySurface(), sequence(
            ifTrue(wet, sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.4, 0.4), state(Blocks.MUD)), state(Blocks.GRASS_BLOCK))),
                ifTrue(UNDER_FLOOR, state(Blocks.DIRT)))),
            ifTrue(sand, sequence(ifTrue(ON_FLOOR, state(Blocks.SAND)), ifTrue(UNDER_FLOOR, state(Blocks.SANDSTONE)))),
            ifTrue(dunes, sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.2, 0.2), state(Blocks.GRASS_BLOCK)), state(Blocks.SAND))),
                ifTrue(UNDER_FLOOR, state(Blocks.SANDSTONE)))),
            ifTrue(scorched, sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.2, 0.2), state(Blocks.TERRACOTTA)), state(Blocks.RED_SAND))),
                ifTrue(UNDER_FLOOR, state(Blocks.RED_SANDSTONE)))),
            ifTrue(cliffs, sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.15, 0.15), state(Blocks.GRASS_BLOCK)), state(Blocks.CALCITE))),
                ifTrue(UNDER_FLOOR, state(Blocks.CALCITE)))),
            ifTrue(alpine, sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(steep(), state(Blocks.STONE)), state(Blocks.GRASS_BLOCK))),
                ifTrue(UNDER_FLOOR, state(Blocks.DIRT))))
        ));
    }
}
