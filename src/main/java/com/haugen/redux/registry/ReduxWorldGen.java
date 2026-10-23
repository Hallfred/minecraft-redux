package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.world.feature.*;
import com.haugen.redux.world.foliage_placer.*;
import com.haugen.redux.world.trunk.OliveTrunkPlacer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.configurations.DeltaFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;

/** Registers only the codecs backed by Redux implementations and feature data. */
public final class ReduxWorldGen {
    public static final TrunkPlacerType<OliveTrunkPlacer> OLIVE_TRUNK_PLACER = Registry.register(BuiltInRegistries.TRUNK_PLACER_TYPE,
            MinecraftRedux.id("olive_trunk_placer"), new TrunkPlacerType<>(OliveTrunkPlacer.CODEC));
    public static final FoliagePlacerType<CypressFoliagePlacer> CYPRESS_FOLIAGE_PLACER_TYPE = Registry.register(BuiltInRegistries.FOLIAGE_PLACER_TYPE,
            MinecraftRedux.id("cypress_foliage_placer"), new FoliagePlacerType<>(CypressFoliagePlacer.CODEC));
    public static final FoliagePlacerType<BirchFoliagePlacer> BIRCH_FOLIAGE_PLACER_TYPE = Registry.register(BuiltInRegistries.FOLIAGE_PLACER_TYPE,
            MinecraftRedux.id("birch_foliage_placer"), new FoliagePlacerType<>(BirchFoliagePlacer.CODEC));
    public static final FoliagePlacerType<GroundedBushFoliagePlacer> GROUNDED_BUSH_PLACER_TYPE = Registry.register(BuiltInRegistries.FOLIAGE_PLACER_TYPE,
            MinecraftRedux.id("grounded_bush_foliage_placer"), new FoliagePlacerType<>(GroundedBushFoliagePlacer.CODEC));

    public static void bootstrap() {
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("water_delta_feature"), new ReduxDeltaFeature(DeltaFeatureConfiguration.CODEC));
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("leveled_random_patch_feature"), new LeveledRandomPatch(LeveledRandomPatchConfig.CODEC));
    }
}
