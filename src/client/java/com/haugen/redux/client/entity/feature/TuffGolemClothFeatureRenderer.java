package com.haugen.redux.client.entity.feature;

import com.haugen.redux.client.entity.model.TuffGolemEntityModel;
import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.TuffGolemEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

public final class TuffGolemClothFeatureRenderer extends RenderLayer<TuffGolemEntity, TuffGolemEntityModel<TuffGolemEntity>> {

    public TuffGolemClothFeatureRenderer(RenderLayerParent<TuffGolemEntity, TuffGolemEntityModel<TuffGolemEntity>> featureRendererContext) {
        super(featureRendererContext);
    }

    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, TuffGolemEntity tuffGolem, float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {

        if (tuffGolem.isInvisible()) {
            return;
        }

        ResourceLocation clothTexture = MinecraftRedux.id("textures/entity/tuff_golem/" + tuffGolem.getColor().getName() + ".png");

        renderColoredCutoutModel(
                this.getParentModel(),
                clothTexture,
                poseStack,

                bufferSource,

                packedLight,

                tuffGolem,

                -1

        );
    }
}

