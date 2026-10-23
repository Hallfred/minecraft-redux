package com.haugen.redux.client;

import net.fabricmc.api.ClientModInitializer;
import com.haugen.redux.block.ReduxBlocks;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;

public class MinecraftReduxClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BlockRenderLayerMap.INSTANCE.putBlock(ReduxBlocks.GOLDEN_GRASS, RenderType.cutout());
		BlockRenderLayerMap.INSTANCE.putBlock(ReduxBlocks.LAVENDER_BUSH, RenderType.cutout());
	}
}
