package com.haugen.redux.worldgen;

import com.haugen.redux.registry.ReduxBiomes;
import com.haugen.redux.content.biome.ThemedBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import static net.minecraft.world.level.levelgen.SurfaceRules.*;

/** Biome-local surface rules serialized into each supported Overworld noise preset. */
public final class ReduxSurfaceRules {
    private static RuleSource state(Block block) { return SurfaceRules.state(block.defaultBlockState()); }
    public static RuleSource makeRules() {
        var wet = isBiome(ReduxBiomes.MARSH, ReduxBiomes.TROPICAL_BASIN);
        var dunes = isBiome(ReduxBiomes.BLOOMING_DUNES);
        var scorched = isBiome(ReduxBiomes.SCORCHED_DUNES);
        var cliffs = isBiome(ReduxBiomes.MARBLE_CLIFFS);
        var alpine = isBiome(ReduxBiomes.ALPINE_MASSIF);
        return ifTrue(abovePreliminarySurface(), sequence(
            soil(isBiome(ReduxBiomes.BAMBOO_WETLANDS), ThemedBlocks.MOSSY_PEAT, ThemedBlocks.PEAT_MUD),
            ifTrue(wet, sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.4, 0.4), state(Blocks.MUD)), state(Blocks.GRASS_BLOCK))),
                ifTrue(UNDER_FLOOR, state(Blocks.DIRT)))),
            ifTrue(dunes, sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.2, 0.2), state(Blocks.COARSE_DIRT)), state(Blocks.SAND))),
                ifTrue(UNDER_FLOOR, state(Blocks.SANDSTONE)))),
            ifTrue(scorched, sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.2, 0.2), state(Blocks.TERRACOTTA)), state(Blocks.RED_SAND))),
                ifTrue(UNDER_FLOOR, state(Blocks.RED_SANDSTONE)))),
            ifTrue(cliffs, sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.15, 0.15), state(Blocks.SMOOTH_QUARTZ)), state(ThemedBlocks.MARBLE))),
                ifTrue(UNDER_FLOOR, state(Blocks.CALCITE)))),
            ifTrue(alpine, sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.2, 0.2), state(Blocks.PACKED_ICE)), state(ThemedBlocks.SCREE))),
                ifTrue(UNDER_FLOOR, state(ThemedBlocks.SCREE)))),
            soil(isBiome(ReduxBiomes.GRAPEVINE_FIELDS), Blocks.COARSE_DIRT, Blocks.TERRACOTTA),
            soil(isBiome(ReduxBiomes.ALPINE_MEADOWS), Blocks.GRASS_BLOCK, Blocks.DIRT),
            soil(isBiome(ReduxBiomes.ANCIENT_FOREST), Blocks.PODZOL, Blocks.DIRT),
            soil(isBiome(ReduxBiomes.CHARRED_FOREST), Blocks.COARSE_DIRT, Blocks.DIRT),
            ifTrue(isBiome(ReduxBiomes.PETRIFIED_BADLANDS), sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.35, 0.2), state(Blocks.GRAVEL)), state(Blocks.WHITE_TERRACOTTA))),
                ifTrue(UNDER_FLOOR, state(Blocks.CLAY))))
        ));
    }
    private static RuleSource soil(ConditionSource biome, Block top, Block under) {
        return ifTrue(biome, sequence(ifTrue(ON_FLOOR, state(top)), ifTrue(UNDER_FLOOR, state(under))));
    }
}
