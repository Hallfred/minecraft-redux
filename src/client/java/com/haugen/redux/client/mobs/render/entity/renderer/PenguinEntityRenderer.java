package com.haugen.redux.client.mobs.render.entity.renderer;

import com.haugen.redux.mobs.FriendsAndFoes;
import com.haugen.redux.client.mobs.render.entity.model.PenguinEntityModel;
import com.haugen.redux.mobs.entity.PenguinEntity;
import com.haugen.redux.client.mobs.init.FriendsAndFoesEntityModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;


import net.minecraft.client.renderer.entity.MobRenderer;
import com.mojang.blaze3d.vertex.PoseStack;


@SuppressWarnings({"rawtypes", "unchecked"})

public final class PenguinEntityRenderer extends MobRenderer<PenguinEntity, PenguinEntityModel<PenguinEntity>>

{
	private static final ResourceLocation PENGUIN_TEXTURE = FriendsAndFoes.makeID("textures/entity/penguin/penguin.png");

	public PenguinEntityRenderer(EntityRendererProvider.Context context) {
		
		super(context, new PenguinEntityModel(context.bakeLayer(FriendsAndFoesEntityModelLayers.PENGUIN_LAYER)), 0.5F);
		
	}

	

	
	@Override
	protected void scale(PenguinEntity penguin, PoseStack poseStack, float partialTickTime) {
		
		float scale = penguin.getAgeScale();
		
		poseStack.scale(scale, scale, scale);
	}
	

	@Override
	
	public ResourceLocation getTextureLocation(PenguinEntity penguin)
	
	{
		return PENGUIN_TEXTURE;
	}
}
