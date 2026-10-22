package com.haugen.redux.client.mobs.render.entity.renderer;

import com.haugen.redux.mobs.FriendsAndFoes;
import com.haugen.redux.client.mobs.render.entity.feature.MoobloomFlowerFeatureRenderer;
import com.haugen.redux.mobs.entity.MoobloomEntity;
import com.haugen.redux.client.mobs.init.FriendsAndFoesEntityModelLayers;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

import net.minecraft.client.renderer.entity.MobRenderer;

@SuppressWarnings({"rawtypes", "unchecked"})

public final class MoobloomEntityRenderer extends MobRenderer<MoobloomEntity, CowModel<MoobloomEntity>>

{

	public MoobloomEntityRenderer(EntityRendererProvider.Context context) {

		super(context, new CowModel(context.bakeLayer(FriendsAndFoesEntityModelLayers.MOOBLOOM_LAYER)), 0.7F);

		this.addLayer(new MoobloomFlowerFeatureRenderer(this));

	}

	@Override

	public ResourceLocation getTextureLocation(MoobloomEntity moobloom)

	{

		var textureId = "textures/entity/moobloom/moobloom_" + moobloom.getVariant().getName();

		return FriendsAndFoes.makeID(textureId + ".png");
	}
}