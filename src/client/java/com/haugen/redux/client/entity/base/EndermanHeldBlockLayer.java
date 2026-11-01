package com.haugen.redux.client.entity.base;

import com.haugen.redux.entity.base.BaseEnderman;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.function.Supplier;

/** Renders at the animated hand attachment, inside the entity's body transforms. */
public class EndermanHeldBlockLayer<T extends GeoAnimatable> extends GeoRenderLayer<T> {
    private final BlockRenderDispatcher blockRenderer;
    private final Supplier<? extends EnderMan> enderman;

    public EndermanHeldBlockLayer(GeoRenderer<T> entityRendererIn, Supplier<? extends EnderMan> enderman) {
        super(entityRendererIn);
        this.blockRenderer = Minecraft.getInstance().getBlockRenderer();
        this.enderman = enderman;
    }

    @Override
    public void render(PoseStack poseStack, T animatable, BakedGeoModel bakedModel, RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        EnderMan entity = enderman.get();
        if (entity == null) return;
        BlockState state = entity.getCarriedBlock();
        if (state == null) return;

        poseStack.pushPose();
        try {
            float lerped = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
            poseStack.mulPose(Axis.YP.rotationDegrees(-lerped));
            poseStack.translate(0, entity.getType().getDimensions().height() - 2.9, 0);

            GeoBone leftArm = getGeoModel().getBone("left_arm").orElse(null);
            if (leftArm == null) return;
            poseStack.mulPose(leftArm.getModelRotationMatrix());
            poseStack.mulPose(Axis.XP.rotationDegrees(-28.6479f));
            poseStack.translate(0.25, -2.2, 0);

            if (entity instanceof BaseEnderman base) {
                var offset = base.getHeldBlockOffset();
                poseStack.translate(offset.x, offset.y, offset.z);
            }

            if (entity.isBaby()) {
                poseStack.translate(0.03, 0.9, -0.3f);
            }

            poseStack.translate(0, 0.6875f, -0.75f);
            poseStack.mulPose(Axis.XP.rotationDegrees(20f));
            poseStack.mulPose(Axis.YP.rotationDegrees(45f));

            poseStack.translate(-1.35, 0.4, 1.35);
            poseStack.scale(0.5f, 0.5f, 0.5f);
            poseStack.mulPose(Axis.YP.rotationDegrees(90));

            this.blockRenderer.renderSingleBlock(state, poseStack, bufferSource, packedLight, OverlayTexture.NO_OVERLAY);
        } finally {
            poseStack.popPose();
        }
    }
}
