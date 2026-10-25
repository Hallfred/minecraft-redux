package com.haugen.redux.client.entity.renderer;

import com.haugen.redux.client.entity.feature.MoobloomFlowerFeatureRenderer;
import com.haugen.redux.client.registry.FriendsAndFoesEntityModelLayers;
import com.haugen.redux.content.mobs.FriendsAndFoes;
import com.haugen.redux.entity.MoobloomEntity;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

@SuppressWarnings({"rawtypes", "unchecked"})

public final class MoobloomEntityRenderer extends MobRenderer<MoobloomEntity, CowModel<MoobloomEntity>> {

    public MoobloomEntityRenderer(EntityRendererProvider.Context context) {

        super(context, new CowModel(context.bakeLayer(FriendsAndFoesEntityModelLayers.MOOBLOOM_LAYER)), 0.7F);

        this.addLayer(new MoobloomFlowerFeatureRenderer(this));

    }

    @Override

    public ResourceLocation getTextureLocation(MoobloomEntity moobloom) {

        var textureId = "textures/entity/moobloom/moobloom_" + moobloom.getVariant().getName();

        return FriendsAndFoes.makeID(textureId + ".png");
    }
}