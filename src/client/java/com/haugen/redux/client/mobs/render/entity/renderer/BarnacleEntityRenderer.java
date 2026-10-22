package com.haugen.redux.client.mobs.render.entity.renderer;

import com.haugen.redux.mobs.FriendsAndFoes;
import com.haugen.redux.client.mobs.render.entity.feature.BarnacleKelpFeatureRenderer;
import com.haugen.redux.client.mobs.render.entity.feature.BarnacleKelpHeadFeatureRenderer;
import com.haugen.redux.client.mobs.render.entity.model.BarnacleEntityModel;
import com.haugen.redux.mobs.entity.BarnacleEntity;
import com.haugen.redux.client.mobs.init.FriendsAndFoesEntityModelLayers;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;



@SuppressWarnings({"rawtypes", "unchecked"})

public final class BarnacleEntityRenderer extends MobRenderer<BarnacleEntity, BarnacleEntityModel<BarnacleEntity>>

{
	private static final ResourceLocation BARNACLE_TEXTURE = FriendsAndFoes.makeID("textures/entity/barnacle/barnacle.png");

	public static final float SCALE = BarnacleEntity.SCALE;

	public BarnacleEntityRenderer(EntityRendererProvider.Context context) {
		super(context, new BarnacleEntityModel(context.bakeLayer(FriendsAndFoesEntityModelLayers.BARNACLE_LAYER)), 0.5F);

		this.addLayer(new BarnacleKelpFeatureRenderer(this));
		this.addLayer(new BarnacleKelpHeadFeatureRenderer(this));
	}

	@Override
	protected void scale(
		
		BarnacleEntity barnacle,
		
		PoseStack poseStack
		
		,float partialTickTime
		
	) {
		poseStack.scale(SCALE, SCALE, SCALE);
	}

	@Override
	
	public boolean shouldRender(BarnacleEntity barnacle, Frustum frustum, double cameraX, double cameraY, double cameraZ)
	
	{
		if (super.shouldRender(barnacle, frustum, cameraX, cameraY, cameraZ)) {
			return true;
		}

		Entity tentacleTarget = barnacle.getTentacleTarget();

		return tentacleTarget != null && frustum.isVisible(new AABB(barnacle.position(), tentacleTarget.position()).inflate(1.0D));
	}

	

	@Override
	
	public ResourceLocation getTextureLocation(BarnacleEntity barnacle)
	
	{
		return BARNACLE_TEXTURE;
	}
}
