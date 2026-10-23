package com.haugen.redux.client;

import net.fabricmc.api.ClientModInitializer;
import com.haugen.redux.block.ReduxBlocks;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.level.GrassColor;

public class MinecraftReduxClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BlockRenderLayerMap.INSTANCE.putBlock(ReduxBlocks.GOLDEN_GRASS, RenderType.cutout());
		for (var set : java.util.List.of(ReduxBlocks.OLIVE, ReduxBlocks.CYPRESS)) {
			BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutoutMipped(), set.leaves);
			BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), set.sapling, set.pottedSapling,
					set.blocks.get(set.name + "_door"), set.blocks.get(set.name + "_trapdoor"));
		}
		BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), ReduxBlocks.CATTAIL.get(), ReduxBlocks.DESERT_GRASS.get(), ReduxBlocks.SCORCHED_GRASS.get(), ReduxBlocks.LAVENDER.get());
		BlockRenderLayerMap.INSTANCE.putBlock(ReduxBlocks.SNAPDRAGON.get(), RenderType.cutout());
		ReduxBlocks.SUCCULENTS.forEach(plant -> BlockRenderLayerMap.INSTANCE.putBlock(plant.get(), RenderType.cutout()));
		net.minecraft.core.registries.BuiltInRegistries.BLOCK.stream().filter(block -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("minecraft-redux") && block instanceof net.minecraft.world.level.block.FlowerPotBlock).forEach(block -> BlockRenderLayerMap.INSTANCE.putBlock(block, RenderType.cutout()));
		ColorProviderRegistry.BLOCK.register((state, level, pos, tint) -> level != null && pos != null
				? BiomeColors.getAverageGrassColor(level, pos) : GrassColor.getDefaultColor(), ReduxBlocks.CATTAIL.get());
		ColorProviderRegistry.ITEM.register((stack, tint) -> tint == 0 ? GrassColor.getDefaultColor() : -1, ReduxBlocks.CATTAIL.get().asItem());
	}
}
