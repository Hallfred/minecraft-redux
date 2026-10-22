package com.haugen.redux.client.mobs.render.entity.feature;

import com.haugen.redux.mobs.FriendsAndFoes;
import com.haugen.redux.client.mobs.render.entity.model.BarnacleEntityModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;


import net.minecraft.client.renderer.MultiBufferSource;



import com.haugen.redux.mobs.entity.BarnacleEntity;



public final class BarnacleKelpFeatureRenderer extends RenderLayer<BarnacleEntity, BarnacleEntityModel<BarnacleEntity>>

{
	private static final ResourceLocation KELP_TEXTURE = FriendsAndFoes.makeID("textures/entity/barnacle/barnacle_kelp.png");

	
	public BarnacleKelpFeatureRenderer(RenderLayerParent<BarnacleEntity, BarnacleEntityModel<BarnacleEntity>> featureRendererContext) {
		super(featureRendererContext);
	}

	
	public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, BarnacleEntity barnacle, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float yRot, float xRot)
	 
	{
		
		if (barnacle.isInvisible()) {
			return;
		}
		

		renderColoredCutoutModel(
			this.getParentModel(),
			KELP_TEXTURE,
			poseStack,
			
			bufferSource,
			 
			packedLight,
			
			barnacle,
			 
			
			-1
			
		);
	}
}
