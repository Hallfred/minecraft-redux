package com.haugen.redux.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** Builds the vanilla biome outline in batches while the filled map is still locked. */
final class ExplorerMapPreview {
    private static final int SIZE = 128;
    private static final int INTERIOR = SIZE - 2;
    final ServerLevel level;
    final MapItemSavedData data;
    private final boolean[] water = new boolean[SIZE * SIZE];
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private final int scale;
    private final int left;
    private final int top;
    private int sampled;
    private int painted;

    ExplorerMapPreview(ServerLevel level, MapItemSavedData data) {
        this.level = level;
        this.data = data;
        scale = 1 << data.scale;
        left = data.centerX / scale - SIZE / 2;
        top = data.centerZ / scale - SIZE / 2;
    }

    boolean step() {
        if (sampled < water.length) {
            int end = Math.min(sampled + 16, water.length);
            for (; sampled < end; sampled++) {
                int x = (left + sampled % SIZE) * scale;
                int z = (top + sampled / SIZE) * scale;
                water[sampled] = level.getBiome(pos.set(x, 0, z)).is(BiomeTags.WATER_ON_MAP_OUTLINES);
            }
            return false;
        }
        int end = Math.min(painted + 128, INTERIOR * INTERIOR);
        for (; painted < end; painted++) paint(1 + painted / INTERIOR, 1 + painted % INTERIOR);
        return painted == INTERIOR * INTERIOR;
    }

    private void paint(int x, int y) {
        int neighbors = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if ((dx != 0 || dy != 0) && water[(y + dy) * SIZE + x + dx]) neighbors++;
            }
        }
        if (!water[y * SIZE + x]) {
            if (neighbors > 0) data.setColor(x, y, MapColor.COLOR_BROWN.getPackedId(
                    neighbors > 3 ? MapColor.Brightness.NORMAL : MapColor.Brightness.LOWEST));
            return;
        }
        MapColor.Brightness brightness;
        if (neighbors == 8) {
            if (y % 2 != 0) return;
            brightness = switch ((x + (int) (Mth.sin(y) * 7.0F)) / 8 % 5) {
                case 0, 4 -> MapColor.Brightness.LOW;
                case 1, 3 -> MapColor.Brightness.NORMAL;
                case 2 -> MapColor.Brightness.HIGH;
                default -> MapColor.Brightness.LOWEST;
            };
        } else if (neighbors > 5) {
            brightness = MapColor.Brightness.NORMAL;
        } else {
            brightness = neighbors > 1 ? MapColor.Brightness.LOW : MapColor.Brightness.LOWEST;
        }
        data.setColor(x, y, MapColor.COLOR_ORANGE.getPackedId(brightness));
    }
}
