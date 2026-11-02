package com.haugen.redux.worldgen;

import com.haugen.redux.mixin.SinglePoolElementAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;

import java.util.function.IntBinaryOperator;

public final class VillagePlacement {
    private VillagePlacement() {}

    public static boolean isVillagePool(ResourceLocation id) {
        return (id.getNamespace().equals("minecraft") || id.getNamespace().equals("minecraft-redux"))
                && id.getPath().startsWith("village/");
    }

    public static boolean isBigTemple(StructurePoolElement element) {
        if (!(element instanceof SinglePoolElementAccessor accessor)) return false;
        return accessor.redux$template().left().filter(id -> id.getNamespace().equals("minecraft-redux")
                && id.getPath().replace("/zombie/", "/").equals("village/plains/houses/big_temple")).isPresent();
    }

    public static boolean hasFlatTerrain(Structure.GenerationContext context) {
        int x = context.chunkPos().getMinBlockX() + 8;
        int z = context.chunkPos().getMinBlockZ() + 8;
        var generator = context.chunkGenerator();
        return hasFlatTerrain((dx, dz) -> generator.getBaseHeight(x + dx, z + dz,
                Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState()), generator.getSeaLevel());
    }

    /** Sample the village core without loading chunks. Allow gentle hills, but reject cliffs and water basins. */
    public static boolean hasFlatTerrain(IntBinaryOperator height, int seaLevel) {
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (int x = -64; x <= 64; x += 32) {
            for (int z = -64; z <= 64; z += 32) {
                int y = height.applyAsInt(x, z);
                if (y < seaLevel) return false;
                min = Math.min(min, y);
                max = Math.max(max, y);
                if (max - min > 24) return false;
            }
        }
        return true;
    }
}
