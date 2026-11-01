package com.haugen.redux.client.entity.base;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class EndermanGlowLayer<T extends GeoAnimatable> extends GeoRenderLayer<T> {
    private final ResourceLocation texture;

    public EndermanGlowLayer(GeoRenderer<T> renderer, ResourceLocation texture) {
        super(renderer);
        this.texture = texture;
    }

    @Override
    public void render(PoseStack poses, T entity, BakedGeoModel model, RenderType type,
                       MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        RenderType glow = RenderType.eyes(texture);
        getRenderer().reRender(model, poses, buffers, entity, glow, buffers.getBuffer(glow),
                partialTick, 0xF000F0, overlay, 0xFFFFFFFF);
    }
}
