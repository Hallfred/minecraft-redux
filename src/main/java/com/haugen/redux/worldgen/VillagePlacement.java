package com.haugen.redux.worldgen;

import com.haugen.redux.mixin.SinglePoolElementAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;

public final class VillagePlacement {
    private VillagePlacement() {}

    public static boolean isVillagePool(ResourceLocation id) {
        return StructurePieceRoles.village(id);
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
        int seaLevel = generator.getSeaLevel();
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (int dx = -32; dx <= 32; dx += 16) {
            for (int dz = -32; dz <= 32; dz += 16) {
                int y = generator.getBaseHeight(x + dx, z + dz,
                        Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
                if (y < seaLevel) return false;
                min = Math.min(min, y);
                max = Math.max(max, y);
                if (max - min > 16) return false;
            }
        }
        return true;
    }
}
