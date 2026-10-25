package com.haugen.redux.client.entity.renderer;

import com.haugen.redux.client.entity.model.WildfireEntityModel;
import com.haugen.redux.client.registry.FriendsAndFoesEntityModelLayers;
import com.haugen.redux.content.mobs.FriendsAndFoes;
import com.haugen.redux.entity.WildfireEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

@SuppressWarnings({"rawtypes", "unchecked"})

public final class WildfireEntityRenderer extends MobRenderer<WildfireEntity, WildfireEntityModel<WildfireEntity>> {
    public static final float SCALE = WildfireEntity.SCALE;
    private static final ResourceLocation WILDFIRE_TEXTURE = FriendsAndFoes.makeID("textures/entity/wildfire/wildfire.png");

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

            , float partialTickTime

    ) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override

    public ResourceLocation getTextureLocation(WildfireEntity wildfire) {
        return WILDFIRE_TEXTURE;
    }
}
