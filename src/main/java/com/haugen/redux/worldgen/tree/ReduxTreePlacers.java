package com.haugen.redux.worldgen.tree;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.mixin.FoliagePlacerTypeInvoker;
import com.haugen.redux.mixin.TrunkPlacerTypeInvoker;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;

public final class ReduxTreePlacers {
    public static final TrunkPlacerType<PalmTrunkPlacer> PALM_TRUNK = Registry.register(
            BuiltInRegistries.TRUNK_PLACER_TYPE, MinecraftRedux.id("palm_trunk"),
            TrunkPlacerTypeInvoker.redux$create(PalmTrunkPlacer.CODEC));
    public static final FoliagePlacerType<PalmFoliagePlacer> PALM_FOLIAGE = Registry.register(
            BuiltInRegistries.FOLIAGE_PLACER_TYPE, MinecraftRedux.id("palm_foliage"),
            FoliagePlacerTypeInvoker.redux$create(PalmFoliagePlacer.CODEC));

    private ReduxTreePlacers() {
    }

    public static void register() { /* Triggers static registration. */ }
}
