package com.haugen.redux.client.entity.renderer;

import com.haugen.redux.client.entity.model.BassModel;
import com.haugen.redux.entity.Bass;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@SuppressWarnings("unused")

public class BassRenderer extends GeoEntityRenderer<Bass> {
    public BassRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new BassModel());
        this.shadowRadius = 0.4F;
    }

    @Override
    public float getMotionAnimThreshold(Bass animatable) {
        return 0.000001f;
    }

    public RenderType getRenderType(Bass entity, float partialTicks, PoseStack stack, @Nullable MultiBufferSource renderTypeBuffer, @Nullable VertexConsumer vertexBuilder, int packedLightIn, ResourceLocation textureLocation) {
        return RenderType.entityCutoutNoCull(textureLocation);
    }
}
