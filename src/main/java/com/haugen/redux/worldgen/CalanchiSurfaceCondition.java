package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.SurfaceRules;

/** Uses the generated floor so narrow rills and overhangs can receive their own strata. */
public record CalanchiSurfaceCondition(Test test) implements SurfaceRules.ConditionSource {
    public enum Test implements StringRepresentable {
        NEAR_SURFACE, STEEP, FLAT, RIDGE_TOP, WATER_EDGE;

        @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    private static final KeyDispatchDataCodec<CalanchiSurfaceCondition> CODEC = KeyDispatchDataCodec.of(
            RecordCodecBuilder.mapCodec(instance -> instance.group(
                    StringRepresentable.fromEnum(Test::values).fieldOf("test").forGetter(CalanchiSurfaceCondition::test)
            ).apply(instance, CalanchiSurfaceCondition::new)));

    static void register() {
        Registry.register(BuiltInRegistries.MATERIAL_CONDITION, MinecraftRedux.id("calanchi_surface"), CODEC.codec());
    }

    @Override public KeyDispatchDataCodec<? extends SurfaceRules.ConditionSource> codec() { return CODEC; }

    @Override public SurfaceRules.Condition apply(SurfaceRules.Context context) {
        return () -> {
            int x = context.blockX & 15, z = context.blockZ & 15;
            var heightmap = Heightmap.Types.OCEAN_FLOOR_WG;
            int height = context.chunk.getHeight(heightmap, x, z);
            if (test == Test.NEAR_SURFACE) return context.blockY >= height - 16;
            if (test == Test.WATER_EDGE) {
                var pos = new net.minecraft.core.BlockPos(context.blockX, context.blockY, context.blockZ);
                for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    var neighbor = pos.relative(side);
                    if (net.minecraft.core.SectionPos.blockToSectionCoord(neighbor.getX()) != context.chunk.getPos().x
                            || net.minecraft.core.SectionPos.blockToSectionCoord(neighbor.getZ()) != context.chunk.getPos().z) continue;
                    if (context.chunk.getFluidState(neighbor).is(net.minecraft.tags.FluidTags.WATER)
                            || context.chunk.getFluidState(neighbor.above()).is(net.minecraft.tags.FluidTags.WATER)) return true;
                }
                return false;
            }
            int reach = test == Test.RIDGE_TOP ? 2 : 1;
            int west = context.chunk.getHeight(heightmap, Math.max(0, x - reach), z);
            int east = context.chunk.getHeight(heightmap, Math.min(15, x + reach), z);
            int north = context.chunk.getHeight(heightmap, x, Math.max(0, z - reach));
            int south = context.chunk.getHeight(heightmap, x, Math.min(15, z + reach));
            int step = Math.max(Math.max(Math.abs(height - west), Math.abs(height - east)),
                    Math.max(Math.abs(height - north), Math.abs(height - south)));
            return test == Test.STEEP ? step >= 3 : step <= 1;
        };
    }
}
