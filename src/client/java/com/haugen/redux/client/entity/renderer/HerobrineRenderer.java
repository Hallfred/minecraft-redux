package com.haugen.redux.client.entity.renderer;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.Herobrine;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;

/**
 * Renders the classic 64x32 Herobrine skin with emissive eyes.
 */
public final class HerobrineRenderer extends LivingEntityRenderer<Herobrine, HumanoidModel<Herobrine>> {
    private static final ResourceLocation SKIN = MinecraftRedux.id("textures/entity/herobrine.png");
    private static final RenderType EYES = RenderType.eyes(SKIN);

    public HerobrineRenderer(EntityRendererProvider.Context context) {
        // The classic layout mirrors the right limbs onto the left and uses 32 texture rows.
        super(context, new HumanoidModel<>(LayerDefinition.create(
                HumanoidModel.createMesh(CubeDeformation.NONE, 0), 64, 32).bakeRoot()), 0);
        addLayer(new GlowingEyes(this));
    }

    @Override
    public ResourceLocation getTextureLocation(Herobrine entity) {
        return SKIN;
    }

    @Override
    protected boolean shouldShowName(Herobrine entity) {
        return false;
    }

    private static final class GlowingEyes extends RenderLayer<Herobrine, HumanoidModel<Herobrine>> {
        private final ModelPart eyes;

        GlowingEyes(HerobrineRenderer renderer) {
            super(renderer);
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("eyes", CubeListBuilder.create()
                    // Only the front faces sample the two white eye regions of the skin.
                    .texOffs(9, 12).addBox(-3, -4, -4.01F, 2, 1, 0, Set.of(Direction.NORTH))
                    .texOffs(13, 12).addBox(1, -4, -4.01F, 2, 1, 0, Set.of(Direction.NORTH)), PartPose.ZERO);
            eyes = LayerDefinition.create(mesh, 64, 32).bakeRoot();
        }

        @Override
        public void render(PoseStack poses, MultiBufferSource buffers, int light, Herobrine entity,
                           float limbSwing, float limbAmount, float partialTick, float age, float yaw, float pitch) {
            if (entity.isInvisible()) return;
            poses.pushPose();
            getParentModel().head.translateAndRotate(poses);
            eyes.render(poses, buffers.getBuffer(EYES), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            poses.popPose();
        }
    }
}
