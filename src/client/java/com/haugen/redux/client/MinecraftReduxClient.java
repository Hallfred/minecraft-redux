package com.haugen.redux.client;

import com.haugen.redux.block.ReduxBlocks;
import com.haugen.redux.client.mob.ReduxSquidRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;

public class MinecraftReduxClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BlockRenderLayerMap.INSTANCE.putBlock(
				ReduxBlocks.PALM_LEAVES,
				RenderType.cutoutMipped()
		);

		BlockRenderLayerMap.INSTANCE.putBlock(
				ReduxBlocks.PALM_SAPLING,
				RenderType.cutout()
		);
		ReduxSquidRenderer.register();
        for (var block : java.util.List.of(ReduxBlocks.COCONUT_CROP,
                com.haugen.redux.plant.ReduxPlants.GOLDEN_GRASS, com.haugen.redux.plant.ReduxPlants.TUMBLEWEED,
                com.haugen.redux.plant.ReduxPlants.PRICKLY_PEAR, com.haugen.redux.plant.ReduxPlants.FLOWERING_CACTUS,
                com.haugen.redux.plant.ReduxPlants.GRAPEVINE)) BlockRenderLayerMap.INSTANCE.putBlock(block, RenderType.cutout());
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register(
                (state, world, pos, index) -> 0xD6B85A, com.haugen.redux.plant.ReduxPlants.GOLDEN_GRASS);
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register(
                (state, world, pos, index) -> 0x5C8F40, com.haugen.redux.plant.ReduxPlants.GRAPEVINE);
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.ITEM.register(
                (stack, index) -> 0xD6B85A, com.haugen.redux.plant.ReduxPlants.GOLDEN_GRASS.asItem());
	}
}