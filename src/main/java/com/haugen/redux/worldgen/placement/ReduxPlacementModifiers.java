package com.haugen.redux.worldgen.placement;

import com.haugen.redux.MinecraftRedux;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

public final class ReduxPlacementModifiers {
    public static final PlacementModifierType<NearSurfaceWaterFilter> NEAR_SURFACE_WATER = register(
            "near_surface_water", NearSurfaceWaterFilter.CODEC);

    public static final PlacementModifierType<DiskLayersPlacement> DISK_LAYERS = register(
            "disk_layers", DiskLayersPlacement.CODEC);
    public static final PlacementModifierType<LandscapeSurfacePlacement> LANDSCAPE_SURFACE = register(
            "landscape_surface", LandscapeSurfacePlacement.CODEC);

    private ReduxPlacementModifiers() {
    }

    private static <P extends PlacementModifier> PlacementModifierType<P> register(String name, MapCodec<P> codec) {
        PlacementModifierType<P> type = () -> codec;
        return Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, MinecraftRedux.id(name), type);
    }

    public static void register() { /* Initialize registry entries before datapack loading. */ }
}
