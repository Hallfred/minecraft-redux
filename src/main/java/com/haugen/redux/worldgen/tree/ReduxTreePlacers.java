package com.haugen.redux.worldgen.tree;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.mixin.FoliagePlacerTypeInvoker;
import com.haugen.redux.mixin.TrunkPlacerTypeInvoker;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;

public final class ReduxTreePlacers {
    public static final TreeDecoratorType<CreakingHeartDecorator> CREAKING_HEART = Registry.register(
            BuiltInRegistries.TREE_DECORATOR_TYPE, MinecraftRedux.id("creaking_heart"),
            new TreeDecoratorType<>(CreakingHeartDecorator.CODEC));
    public static final TreeDecoratorType<ShelfMushroomDecorator> SHELF_MUSHROOM = Registry.register(
            BuiltInRegistries.TREE_DECORATOR_TYPE, MinecraftRedux.id("shelf_mushroom"),
            new TreeDecoratorType<>(ShelfMushroomDecorator.CODEC));
    public static final TrunkPlacerType<PalmTrunkPlacer> PALM_TRUNK = Registry.register(
            BuiltInRegistries.TRUNK_PLACER_TYPE, MinecraftRedux.id("palm_trunk"),
            TrunkPlacerTypeInvoker.redux$create(PalmTrunkPlacer.CODEC));
    public static final FoliagePlacerType<PalmFoliagePlacer> PALM_FOLIAGE = Registry.register(
            BuiltInRegistries.FOLIAGE_PLACER_TYPE, MinecraftRedux.id("palm_foliage"),
            FoliagePlacerTypeInvoker.redux$create(PalmFoliagePlacer.CODEC));
    public static final FoliagePlacerType<CypressFoliagePlacer> CYPRESS_FOLIAGE = Registry.register(
            BuiltInRegistries.FOLIAGE_PLACER_TYPE, MinecraftRedux.id("cypress_foliage_placer"),
            FoliagePlacerTypeInvoker.redux$create(CypressFoliagePlacer.CODEC));
    public static final FoliagePlacerType<BirchFoliagePlacer> BIRCH_FOLIAGE = Registry.register(
            BuiltInRegistries.FOLIAGE_PLACER_TYPE, MinecraftRedux.id("birch_foliage_placer"),
            FoliagePlacerTypeInvoker.redux$create(BirchFoliagePlacer.CODEC));
    public static final FoliagePlacerType<GroundedBushFoliagePlacer> GROUNDED_BUSH_FOLIAGE = Registry.register(
            BuiltInRegistries.FOLIAGE_PLACER_TYPE, MinecraftRedux.id("grounded_bush_foliage_placer"),
            FoliagePlacerTypeInvoker.redux$create(GroundedBushFoliagePlacer.CODEC));

    private ReduxTreePlacers() {
    }

    public static void register() { /* Triggers static registration. */ }
}
