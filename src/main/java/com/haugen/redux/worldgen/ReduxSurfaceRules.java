package com.haugen.redux.worldgen;

import com.haugen.redux.registry.ReduxBiomes;
import com.haugen.redux.content.biome.ThemedBlocks;
import com.haugen.redux.content.stone.StoneContent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import static net.minecraft.world.level.levelgen.SurfaceRules.*;

/** Biome-local surface rules serialized into each supported Overworld noise preset. */
public final class ReduxSurfaceRules {
    private static RuleSource state(Block block) { return SurfaceRules.state(block.defaultBlockState()); }
    public static RuleSource makeRules() {
        var wet = isBiome(ReduxBiomes.MARSH, ReduxBiomes.TROPICAL_BASIN, ReduxBiomes.BAMBOO_WETLANDS);
        var scorched = isBiome(ReduxBiomes.SCORCHED_DUNES);
        var cliffs = isBiome(ReduxBiomes.MARBLE_CLIFFS, ReduxBiomes.WOODED_MARBLE_CLIFFS);
        var alpine = isBiome(ReduxBiomes.ALPINE_MASSIF);
        return ifTrue(abovePreliminarySurface(), sequence(
            ifTrue(theme("glacial_chasm", "frozen_cliffs"), sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.2, 0.4), state(Blocks.SNOW_BLOCK)), state(Blocks.PACKED_ICE))),
                ifTrue(stoneDepthCheck(0, true, 24, net.minecraft.world.level.levelgen.placement.CaveSurface.FLOOR),
                        sequence(ifTrue(noiseCondition(Noises.SURFACE, 0.4, 1.2), state(Blocks.BLUE_ICE)), state(Blocks.PACKED_ICE))))),
            ifTrue(theme("sandstone_valley"), sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.4, 0.2), state(Blocks.SAND)), state(Blocks.SANDSTONE))),
                ifTrue(stoneDepthCheck(0, true, 20, net.minecraft.world.level.levelgen.placement.CaveSurface.FLOOR),
                        sequence(ifTrue(noiseCondition(Noises.SURFACE, 0.3, 1.0), state(Blocks.SMOOTH_SANDSTONE)), state(Blocks.SANDSTONE))))),
            soil(isBiome(ReduxBiomes.TUNDRA), Blocks.DEEPSLATE, Blocks.DEEPSLATE),
            soil(isBiome(ReduxBiomes.CALANCHI), StoneContent.LIMESTONE.base(), StoneContent.LIMESTONE.base()),
            ifTrue(wet, sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.4, 0.4), state(Blocks.MUD)),
                        ifTrue(isBiome(ReduxBiomes.BAMBOO_WETLANDS), sequence(
                                ifTrue(noiseCondition(Noises.SURFACE, 0.4, 1.0), state(ThemedBlocks.PEAT_MUD)), state(Blocks.GRASS_BLOCK))), state(Blocks.GRASS_BLOCK))),
                ifTrue(UNDER_FLOOR, state(Blocks.DIRT)))),
            ifTrue(scorched, sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.2, 0.2), state(Blocks.TERRACOTTA)), state(Blocks.RED_SAND))),
                ifTrue(UNDER_FLOOR, state(Blocks.RED_SANDSTONE)))),
            ifTrue(cliffs, sequence(
                ifTrue(ON_FLOOR, state(Blocks.GRASS_BLOCK)),
                ifTrue(UNDER_FLOOR, state(Blocks.DIRT)))),
            ifTrue(alpine, sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.2, 0.2), state(Blocks.PACKED_ICE)), state(ThemedBlocks.SCREE))),
                ifTrue(UNDER_FLOOR, state(ThemedBlocks.SCREE)))),
            soil(isBiome(ReduxBiomes.GRAPEVINE_FIELDS), Blocks.COARSE_DIRT, Blocks.TERRACOTTA),
            soil(isBiome(ReduxBiomes.ALPINE_MEADOWS), Blocks.GRASS_BLOCK, Blocks.DIRT),
            soil(isBiome(ReduxBiomes.ANCIENT_FOREST), Blocks.PODZOL, Blocks.DIRT),
            soil(isBiome(ReduxBiomes.CHARRED_FOREST), Blocks.COARSE_DIRT, Blocks.DIRT),
            ifTrue(isBiome(ReduxBiomes.PETRIFIED_BADLANDS), sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.35, 0.2), state(Blocks.SAND)), state(Blocks.SANDSTONE))),
                ifTrue(UNDER_FLOOR, state(Blocks.CLAY))))
        ));
    }
    @SuppressWarnings("unchecked")
    private static ConditionSource theme(String... names) {
        return isBiome(java.util.Arrays.stream(names).map(name -> net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.BIOME, com.haugen.redux.MinecraftRedux.id(name)))
                .toArray(net.minecraft.resources.ResourceKey[]::new));
    }
    private static RuleSource soil(ConditionSource biome, Block top, Block under) {
        return ifTrue(biome, sequence(ifTrue(ON_FLOOR, state(top)), ifTrue(UNDER_FLOOR, state(under))));
    }
}
