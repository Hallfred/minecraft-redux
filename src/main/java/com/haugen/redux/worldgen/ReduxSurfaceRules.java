package com.haugen.redux.worldgen;

import com.haugen.redux.registry.ReduxBiomes;
import com.haugen.redux.content.biome.ThemedBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.placement.CaveSurface;
import static com.haugen.redux.worldgen.CalanchiSurfaceCondition.Test.*;
import static net.minecraft.world.level.levelgen.SurfaceRules.*;

/** Biome-local surface rules serialized into each supported Overworld noise preset. */
public final class ReduxSurfaceRules {
    private static RuleSource state(Block block) { return SurfaceRules.state(block.defaultBlockState()); }
    public static RuleSource makeRules() {
        var wet = theme("marsh", "tropical_basin", "bamboo_wetlands", "dark_swamp");
        var scorched = isBiome(ReduxBiomes.SCORCHED_DUNES);
        var cliffs = isBiome(ReduxBiomes.MARBLE_CLIFFS, ReduxBiomes.WOODED_MARBLE_CLIFFS);
        var alpine = isBiome(ReduxBiomes.ALPINE_MASSIF);
        return sequence(calanchi(), ifTrue(abovePreliminarySurface(), sequence(
            ifTrue(theme("glacial_chasm", "frozen_cliffs"), sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.2, 0.4), state(Blocks.SNOW_BLOCK)), state(Blocks.PACKED_ICE))),
                ifTrue(stoneDepthCheck(0, true, 24, net.minecraft.world.level.levelgen.placement.CaveSurface.FLOOR),
                        sequence(ifTrue(noiseCondition(Noises.SURFACE, 0.4, 1.2), state(Blocks.BLUE_ICE)), state(Blocks.PACKED_ICE))))),
            ifTrue(theme("sandstone_valley"), sequence(
                ifTrue(ON_FLOOR, sequence(ifTrue(noiseCondition(Noises.SURFACE, -0.4, 0.2), state(Blocks.SAND)), state(Blocks.SANDSTONE))),
                ifTrue(stoneDepthCheck(0, true, 20, net.minecraft.world.level.levelgen.placement.CaveSurface.FLOOR),
                        sequence(ifTrue(noiseCondition(Noises.SURFACE, 0.3, 1.0), state(Blocks.SMOOTH_SANDSTONE)), state(Blocks.SANDSTONE))))),
            soil(isBiome(ReduxBiomes.TUNDRA), Blocks.DEEPSLATE, Blocks.DEEPSLATE),
            soil(theme("mud_beach"), Blocks.MUD, Blocks.CLAY),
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
            soil(isBiome(ReduxBiomes.ANCIENT_FOREST), Blocks.PODZOL, Blocks.DIRT)
        )));
    }

    private static RuleSource calanchi() {
        var flats = isBiome(ReduxBiomes.BIANCANE_FLATS);
        var crest = isBiome(ReduxBiomes.CALANCHI_CREST);
        var steep = new CalanchiSurfaceCondition(STEEP);
        var flat = new CalanchiSurfaceCondition(FLAT);
        var valley = not(atLeast(73));
        var dryPatches = noiseCondition(Noises.SURFACE, 0.16, 1.3);
        var gravelPatches = noiseCondition(Noises.SURFACE, -1.3, -0.24);
        var calcite = state(Blocks.CALCITE);
        var clay = state(ThemedBlocks.DRY_CLAY);
        var marl = state(ThemedBlocks.MARL);
        var ridgeTop = new CalanchiSurfaceCondition(RIDGE_TOP);
        var wadi = sequence(ifTrue(not(waterBlockCheck(0, 0)), state(Blocks.MUD)),
                ifTrue(new CalanchiSurfaceCondition(WATER_EDGE), state(Blocks.MUD)),
                ifTrue(gravelPatches, state(Blocks.GRAVEL)), ifTrue(dryPatches, state(Blocks.COARSE_DIRT)),
                state(Blocks.PACKED_MUD));
        var strata = sequence(
                band(77, state(Blocks.WHITE_TERRACOTTA)),
                band(85, calcite), band(94, state(Blocks.WHITE_TERRACOTTA)),
                band(102, sequence(ifTrue(noiseCondition(Noises.SURFACE_SECONDARY, 0.22, 1.4), state(ThemedBlocks.GYPSUM)), calcite)),
                band(111, state(Blocks.WHITE_TERRACOTTA)), band(121, calcite),
                ifTrue(gravelPatches, clay), marl);
        return ifTrue(isBiome(ReduxBiomes.CALANCHI, ReduxBiomes.BIANCANE_FLATS, ReduxBiomes.CALANCHI_CREST),
                ifTrue(atLeast(50), ifTrue(new CalanchiSurfaceCondition(NEAR_SURFACE), sequence(
                        ifTrue(ON_FLOOR, sequence(
                                ifTrue(valley, ifTrue(not(steep), wadi)),
                                ifTrue(atLeast(100), ifTrue(ridgeTop, sequence(ifTrue(crest, state(Blocks.GRASS_BLOCK)),
                                        ifTrue(dryPatches, state(ThemedBlocks.HARDENED_DIRT)), state(Blocks.GRASS_BLOCK)))),
                                ifTrue(flat, ifTrue(flats, ifTrue(atLeast(74), state(ThemedBlocks.HARDENED_DIRT)))),
                                ifTrue(steep, strata),
                                ifTrue(flats, ifTrue(atLeast(73), sequence(ifTrue(gravelPatches, calcite), marl))),
                                ifTrue(dryPatches, clay), marl)),
                        ifTrue(steep, ifTrue(atLeast(74), strata)),
                        ifTrue(stoneDepthCheck(1, false, CaveSurface.FLOOR), sequence(
                                ifTrue(atLeast(100), ifTrue(ridgeTop, ifTrue(crest, state(Blocks.DIRT)))), clay)),
                        ifTrue(stoneDepthCheck(3, false, CaveSurface.FLOOR), marl),
                        ifTrue(stoneDepthCheck(5, false, CaveSurface.FLOOR), state(Blocks.TUFF))))));
    }

    private static ConditionSource atLeast(int y) { return yBlockCheck(VerticalAnchor.absolute(y), 0); }
    private static RuleSource band(int y, RuleSource material) {
        return ifTrue(atLeast(y), ifTrue(not(atLeast(y + 1)), material));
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
