package com.haugen.redux.client.entity.base;

import com.haugen.redux.entity.base.BaseCreeper;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Selects the model and texture from the synchronized creeper state.
 */
public class BaseCreeperRenderer<T extends BaseCreeper> extends GeoEntityRenderer<T> {
    public BaseCreeperRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(T creeper) {
                return creeper.type.model().apply(creeper);
            }

            @Override
            public ResourceLocation getTextureResource(T creeper) {
                return creeper.type.texture().apply(creeper);
            }

            @Override
            public ResourceLocation getAnimationResource(T creeper) {
                return creeper.type.animation().apply(creeper);
            }
        });
        this.shadowRadius = 0.5F;
        addRenderLayer(new GeoRenderLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, T creeper, BakedGeoModel model, RenderType renderType,
                               MultiBufferSource buffers, VertexConsumer buffer, float partialTick,
                               int light, int overlay) {
                if (creeper.isInvisible() || creeper.type.glowingTexture() == null) return;
                RenderType glow = RenderType.eyes(creeper.type.glowingTexture().apply(creeper));
                getRenderer().reRender(model, poseStack, buffers, creeper, glow,
                        buffers.getBuffer(glow), partialTick, 0xF000F0, overlay, 0xFFFFFFFF);
            }
        });
        addRenderLayer(new GeoRenderLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, T creeper, BakedGeoModel model, RenderType renderType,
                               MultiBufferSource buffers, VertexConsumer buffer, float partialTick,
                               int light, int overlay) {
                if (!creeper.isPowered() || creeper.isInvisible() || creeper.type.chargedTexture() == null) return;
                float offset = (creeper.tickCount + partialTick) * 0.01F;
                RenderType energy = RenderType.energySwirl(creeper.type.chargedTexture().apply(creeper), offset, offset);
                poseStack.pushPose();
                poseStack.scale(1.02F, 1.02F, 1.02F);
                getRenderer().reRender(model, poseStack, buffers, creeper, energy,
                        buffers.getBuffer(energy), partialTick, light, overlay, 0xFF808080);
                poseStack.popPose();
            }
        });
    }
}
