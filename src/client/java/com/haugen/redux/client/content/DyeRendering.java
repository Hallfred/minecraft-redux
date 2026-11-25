package com.haugen.redux.client.content;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.dye.DyeContent;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BedBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;

public final class DyeRendering {
    private static final Map<Block, Material> MATERIALS = new HashMap<>();
    private static final Map<Block, BlockEntity> ITEM_MODELS = new HashMap<>();

    private DyeRendering() {
    }

    public static void register() {
        for (var set : DyeContent.sets()) {
            BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.translucent(), set.glass(), set.pane());
            BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), set.candle(), set.candleCake());
            MATERIALS.put(set.box(), new Material(Sheets.SHULKER_SHEET,
                    MinecraftRedux.id("entity/shulker/shulker_" + set.name())));
            ITEM_MODELS.put(set.box(), new ShulkerBoxBlockEntity(BlockPos.ZERO, set.box().defaultBlockState()));
            MATERIALS.put(set.bed(), new Material(Sheets.BED_SHEET, MinecraftRedux.id("entity/bed/" + set.name())));
            ITEM_MODELS.put(set.bed(), new BedBlockEntity(BlockPos.ZERO, set.bed().defaultBlockState()));
        }
    }

    public static Material material(BlockEntity entity, Material fallback) {
        return MATERIALS.getOrDefault(entity.getBlockState().getBlock(), fallback);
    }

    public static BlockEntity itemModel(Block block) {
        return ITEM_MODELS.get(block);
    }
}
