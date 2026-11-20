package com.haugen.redux.client.entity;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.client.entity.model.CreakingModel;
import com.haugen.redux.client.entity.model.SmallSulfurCubeModel;
import com.haugen.redux.client.entity.model.SulfurCubeModel;
import com.haugen.redux.client.registry.ReduxEntityModelLayers;
import com.haugen.redux.content.drop.DropMobs;
import com.haugen.redux.entity.CreakingEntity;
import com.haugen.redux.entity.SulfurCubeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;

public final class DropMobRendering {
    private DropMobRendering() {
    }

    public static void register() {
        EntityRendererRegistry.register(DropMobs.CREAKING, CreakingRenderer::new);
        EntityRendererRegistry.register(DropMobs.SULFUR_CUBE, SulfurCubeRenderer::new);
    }

    private static final class CreakingRenderer extends MobRenderer<CreakingEntity, CreakingModel> {
        private static final ResourceLocation TEXTURE = MinecraftRedux.id("textures/entity/creaking/creaking.png");
        private static final ResourceLocation EYES = MinecraftRedux.id("textures/entity/creaking/creaking_eyes.png");

        CreakingRenderer(EntityRendererProvider.Context context) {
            super(context, new CreakingModel(context.bakeLayer(ReduxEntityModelLayers.CREAKING_LAYER)), 0.45F);
            addLayer(new EyesLayer(this));
        }

        @Override
        public ResourceLocation getTextureLocation(CreakingEntity entity) {
            return TEXTURE;
        }
    }

    private static final class EyesLayer extends RenderLayer<CreakingEntity, CreakingModel> {
        EyesLayer(CreakingRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, CreakingEntity entity,
                           float limbSwing, float limbAmount, float partialTick, float age, float yaw, float pitch) {
            if (entity.isInvisible()) return;
            getParentModel().root().render(pose, buffers.getBuffer(RenderType.eyes(CreakingRenderer.EYES)),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    private static final class SulfurCubeRenderer extends MobRenderer<SulfurCubeEntity, SulfurCubeModel> {
        SulfurCubeRenderer(EntityRendererProvider.Context context) {
            super(context, new SulfurCubeModel(context.bakeLayer(ReduxEntityModelLayers.SULFUR_CUBE_INNER_LAYER), true), 0.25F);
            addLayer(new InnerLayer(this, context));
            addLayer(new OuterLayer(this, context));
        }

        private static ResourceLocation texture(String suffix) {
            return MinecraftRedux.id("textures/entity/sulfur_cube/sulfur_cube_" + suffix + ".png");
        }

        @Override
        public ResourceLocation getTextureLocation(SulfurCubeEntity entity) {
            return texture("inner");
        }

        @Override
        protected void scale(SulfurCubeEntity entity, PoseStack pose, float partialTick) {
            float size = entity.getSize();
            float squish = entity.absorbed().isEmpty()
                    ? Mth.lerp(partialTick, entity.oSquish, entity.squish) / (size * 0.5F + 1)
                    : 0;
            float progress = 1 / (squish + 1);
            float modelScale = entity.isTiny() ? 1 : 0.5F;
            pose.scale(progress * size * modelScale, 1 / progress * size * modelScale,
                    progress * size * modelScale);
            // LivingEntityRenderer subtracts 1.501 after scaling. Rest the shell's lower face at the feet.
            float shellHalfHeight = (entity.isTiny() ? 5 : 9) / 16.0F;
            pose.translate(0, 1.501F - shellHalfHeight, 0);
        }

        @Override
        public void render(SulfurCubeEntity entity, float yaw, float partialTick, PoseStack pose,
                           MultiBufferSource buffers, int light) {
            shadowRadius = 0.25F * entity.getSize();
            super.render(entity, yaw, partialTick, pose, buffers, light);
        }
    }

    private static final class InnerLayer extends RenderLayer<SulfurCubeEntity, SulfurCubeModel> {
        private final SulfurCubeModel innerModel;
        private final SmallSulfurCubeModel smallInnerModel;
        private final BlockRenderDispatcher blocks;

        InnerLayer(SulfurCubeRenderer renderer, EntityRendererProvider.Context context) {
            super(renderer);
            innerModel = new SulfurCubeModel(context.bakeLayer(ReduxEntityModelLayers.SULFUR_CUBE_INNER_LAYER));
            smallInnerModel = new SmallSulfurCubeModel(context.bakeLayer(ReduxEntityModelLayers.SMALL_SULFUR_CUBE_INNER_LAYER));
            blocks = context.getBlockRenderDispatcher();
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, SulfurCubeEntity entity,
                           float limbSwing, float limbAmount, float partialTick, float age, float yaw, float pitch) {
            if (entity.isInvisible()) return;
            if (entity.absorbed().getItem() instanceof BlockItem block) {
                pose.pushPose();
                pose.mulPose(Axis.XP.rotationDegrees(180));
                if (entity.isTiny()) pose.scale(0.5F, 0.5F, 0.5F);
                pose.translate(-0.5F, -0.5F, -0.5F);
                // Use entity buffers so the core is drawn before the translucent shell.
                MultiBufferSource coreBuffers = type -> buffers.getBuffer(
                        type == Sheets.translucentCullBlockSheet() || type == Sheets.translucentItemSheet()
                                ? RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS)
                                : RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
                blocks.renderSingleBlock(block.getBlock().defaultBlockState(), pose, coreBuffers, light,
                        LivingEntityRenderer.getOverlayCoords(entity, 0));
                pose.popPose();
                return;
            }
            ResourceLocation texture = SulfurCubeRenderer.texture(entity.isTiny() ? "inner_small" : "inner");
            SulfurCubeModel model = entity.isTiny() ? smallInnerModel : innerModel;
            model.root().render(pose, buffers.getBuffer(RenderType.entitySolid(texture)), light,
                    LivingEntityRenderer.getOverlayCoords(entity, 0));
        }
    }

    private static final class OuterLayer extends RenderLayer<SulfurCubeEntity, SulfurCubeModel> {
        private final SulfurCubeModel outerModel;
        private final SmallSulfurCubeModel smallOuterModel;

        OuterLayer(SulfurCubeRenderer renderer, EntityRendererProvider.Context context) {
            super(renderer);
            outerModel = new SulfurCubeModel(context.bakeLayer(ReduxEntityModelLayers.SULFUR_CUBE_LAYER));
            smallOuterModel = new SmallSulfurCubeModel(context.bakeLayer(ReduxEntityModelLayers.SMALL_SULFUR_CUBE_LAYER));
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, SulfurCubeEntity entity,
                           float limbSwing, float limbAmount, float partialTick, float age, float yaw, float pitch) {
            if (entity.isInvisible()) return;
            boolean small = entity.isTiny();
            SulfurCubeModel model = small ? smallOuterModel : outerModel;
            ResourceLocation texture = SulfurCubeRenderer.texture(small ? "outer_small" : "outer");
            model.root().render(pose, buffers.getBuffer(RenderType.entityTranslucent(texture)), light,
                    LivingEntityRenderer.getOverlayCoords(entity, 0));
        }
    }
}
