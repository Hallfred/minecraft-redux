package com.haugen.redux.client.entity;

import com.haugen.redux.content.drop.DropMobs;
import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.entity.CreakingEntity;
import com.haugen.redux.entity.SulfurCubeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class DropMobRendering {
    private DropMobRendering() {
    }

    public static void register() {
        EntityRendererRegistry.register(DropMobs.CREAKING, CreakingRenderer::new);
        EntityRendererRegistry.register(DropMobs.SULFUR_CUBE, SulfurCubeRenderer::new);
    }

    private abstract static class BlockRenderer<T extends Entity> extends EntityRenderer<T> {
        private final BlockRenderDispatcher blocks;

        BlockRenderer(EntityRendererProvider.Context context, float shadow) {
            super(context);
            blocks = context.getBlockRenderDispatcher();
            shadowRadius = shadow;
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return TextureAtlas.LOCATION_BLOCKS;
        }

        void part(PoseStack pose, MultiBufferSource buffers, int light, BlockState block,
                  float x, float y, float z, float width, float height, float depth) {
            pose.pushPose();
            pose.translate(x, y, z);
            pose.scale(width, height, depth);
            blocks.renderSingleBlock(block, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    private static final class CreakingRenderer extends BlockRenderer<CreakingEntity> {
        CreakingRenderer(EntityRendererProvider.Context context) {
            super(context, 0.45F);
        }

        @Override
        public void render(CreakingEntity mob, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            var wood = WoodContent.PALE_OAK.log().defaultBlockState();
            var bark = WoodContent.PALE_OAK.tree().parts.get(com.haugen.redux.content.wood.TreeContent.Part.WOOD).defaultBlockState();
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, mob.yBodyRotO, mob.yBodyRot)));
            float walk = mob.watched() ? 0 : Mth.sin(mob.walkAnimation.position(partial) * 0.8F)
                    * mob.walkAnimation.speed(partial) * 55;
            part(pose, buffers, light, bark, -0.23F, 1.06F, -0.16F, 0.46F, 0.92F, 0.32F);
            part(pose, buffers, light, wood, -0.23F, 1.98F, -0.17F, 0.46F, 0.54F, 0.34F);
            part(pose, buffers, light, bark, 0.13F, 2.32F, -0.16F, 0.11F, 0.30F, 0.13F);
            for (int side : new int[]{-1, 1}) {
                float eye = side == -1 ? -0.16F : 0.07F;
                part(pose, buffers, LightTexture.FULL_BRIGHT, Blocks.SHROOMLIGHT.defaultBlockState(),
                        eye, 2.20F, 0.169F, 0.09F, 0.06F, 0.022F);
                pose.pushPose();
                pose.translate(side * 0.27F, 1.88F, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(side * 10));
                pose.mulPose(Axis.XP.rotationDegrees(-walk * side));
                part(pose, buffers, light, bark, -0.07F, -0.93F, -0.08F, 0.14F, 0.96F, 0.17F);
                pose.popPose();
                pose.pushPose();
                pose.translate(side * 0.13F, 1.13F, 0);
                pose.mulPose(Axis.XP.rotationDegrees(walk * side));
                part(pose, buffers, light, wood, -0.08F, -1.13F, -0.09F, 0.16F, 1.15F, 0.21F);
                pose.popPose();
            }
            pose.popPose();
            super.render(mob, yaw, partial, pose, buffers, light);
        }
    }

    private static final class SulfurCubeRenderer extends BlockRenderer<SulfurCubeEntity> {
        SulfurCubeRenderer(EntityRendererProvider.Context context) {
            super(context, 0.38F);
        }

        @Override
        public void render(SulfurCubeEntity mob, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            float width = mob.getBbWidth();
            float height = mob.getBbHeight() * (1 + Mth.clamp(Mth.lerp(partial, mob.oSquish, mob.squish), -0.3F, 0.3F));
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.scale(width, height, width);
            var sulfur = StoneContent.SULFUR.base().defaultBlockState();
            part(pose, buffers, light, sulfur, -0.5F, 0, -0.5F, 1, 0.19F, 1);
            part(pose, buffers, light, sulfur, -0.5F, 0.81F, -0.5F, 1, 0.19F, 1);
            part(pose, buffers, light, sulfur, -0.5F, 0.19F, -0.5F, 0.18F, 0.62F, 1);
            part(pose, buffers, light, sulfur, 0.32F, 0.19F, -0.5F, 0.18F, 0.62F, 1);
            BlockState core = mob.absorbed().getItem() instanceof BlockItem block ? block.getBlock().defaultBlockState()
                    : Blocks.HONEYCOMB_BLOCK.defaultBlockState();
            part(pose, buffers, light, core, -0.32F, 0.19F, -0.4F, 0.64F, 0.62F, 0.8F);
            for (float x : new float[]{-0.23F, 0.11F}) {
                part(pose, buffers, light, Blocks.BROWN_TERRACOTTA.defaultBlockState(),
                        x, 0.59F, 0.414F, 0.12F, 0.12F, 0.07F);
            }
            pose.popPose();
            super.render(mob, yaw, partial, pose, buffers, light);
        }
    }
}
