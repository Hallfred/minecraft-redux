package com.haugen.redux.client.entity.renderer;

import com.haugen.redux.client.entity.model.PenguinEntityModel;
import com.haugen.redux.client.registry.FriendsAndFoesEntityModelLayers;
import com.haugen.redux.content.mobs.FriendsAndFoes;
import com.haugen.redux.entity.PenguinEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;


@SuppressWarnings({"rawtypes", "unchecked"})

public final class PenguinEntityRenderer extends MobRenderer<PenguinEntity, PenguinEntityModel<PenguinEntity>> {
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

    public ResourceLocation getTextureLocation(PenguinEntity penguin) {
        return PENGUIN_TEXTURE;
    }
}
