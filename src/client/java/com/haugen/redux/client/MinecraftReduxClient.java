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
	}
}