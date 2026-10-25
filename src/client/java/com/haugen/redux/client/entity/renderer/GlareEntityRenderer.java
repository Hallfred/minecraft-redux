package com.haugen.redux.client.entity.renderer;

import com.haugen.redux.client.entity.feature.GlareFlowerFeatureRenderer;
import com.haugen.redux.client.entity.model.GlareEntityModel;
import com.haugen.redux.client.registry.FriendsAndFoesEntityModelLayers;
import com.haugen.redux.content.mobs.FriendsAndFoes;
import com.haugen.redux.entity.GlareEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

@SuppressWarnings({"all"})

public final class GlareEntityRenderer extends MobRenderer<GlareEntity, GlareEntityModel<GlareEntity>> {
    private static final ResourceLocation TEXTURE = FriendsAndFoes.makeID("textures/entity/glare/glare.png");

    public GlareEntityRenderer(EntityRendererProvider.Context context) {

        super(context, new GlareEntityModel(context.bakeLayer(FriendsAndFoesEntityModelLayers.GLARE_LAYER)), 0.4F);

        this.addLayer(new GlareFlowerFeatureRenderer(this));
    }

    @Override
    protected void scale(GlareEntity glare, PoseStack poseStack, float partialTickTime) {
        float scale = glare.getAgeScale();
        poseStack.scale(scale, scale, scale);
    }

    @Override

    public ResourceLocation getTextureLocation(GlareEntity glare) {
        return TEXTURE;
    }
}