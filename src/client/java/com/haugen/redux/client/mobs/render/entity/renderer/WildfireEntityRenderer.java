package com.haugen.redux.client.mobs.render.entity.renderer;

import com.haugen.redux.mobs.FriendsAndFoes;
import com.haugen.redux.client.mobs.render.entity.model.WildfireEntityModel;
import com.haugen.redux.mobs.entity.WildfireEntity;
import com.haugen.redux.client.mobs.init.FriendsAndFoesEntityModelLayers;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

@SuppressWarnings({"rawtypes", "unchecked"})

public final class WildfireEntityRenderer extends MobRenderer<WildfireEntity, WildfireEntityModel<WildfireEntity>>

{
	private static final ResourceLocation WILDFIRE_TEXTURE = FriendsAndFoes.makeID("textures/entity/wildfire/wildfire.png");

	public static final float SCALE = WildfireEntity.SCALE;

	public WildfireEntityRenderer(EntityRendererProvider.Context context) {
		super(context, new WildfireEntityModel(context.bakeLayer(FriendsAndFoesEntityModelLayers.WILDFIRE_CROWN_LAYER)), 0.35F);
	}

	@Override
	protected int getBlockLightLevel(WildfireEntity wildfire, BlockPos blockPos) {
		return 15;
	}

	@Override
	protected void scale(

		WildfireEntity wildfire,

		PoseStack poseStack

		,float partialTickTime

	) {
		poseStack.scale(SCALE, SCALE, SCALE);
	}

	@Override

	public ResourceLocation getTextureLocation(WildfireEntity wildfire)

	{
		return WILDFIRE_TEXTURE;
	}
}
