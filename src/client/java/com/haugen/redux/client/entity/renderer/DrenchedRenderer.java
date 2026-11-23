package com.haugen.redux.client.entity.renderer;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.Drenched;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class DrenchedRenderer extends HumanoidMobRenderer<Drenched, SkeletonModel<Drenched>> {
    private static final ResourceLocation[] TEXTURES = {
            MinecraftRedux.id("textures/entity/drenched/purple.png"),
            MinecraftRedux.id("textures/entity/drenched/red.png"),
            MinecraftRedux.id("textures/entity/drenched/yellow.png")
    };

    public DrenchedRenderer(EntityRendererProvider.Context context) {
        super(context, new DrenchedModel(DrenchedModel.createBodyLayer().bakeRoot()), 0.5F);
        addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(context.bakeLayer(ModelLayers.SKELETON_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.SKELETON_OUTER_ARMOR)), context.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(Drenched drenched) {
        return TEXTURES[Math.floorMod(drenched.getUUID().hashCode(), TEXTURES.length)];
    }

    @Override
    protected void setupRotations(Drenched drenched, PoseStack pose, float age, float yaw, float partialTick, float scale) {
        super.setupRotations(drenched, pose, age, yaw, partialTick, scale);
        float swim = drenched.getSwimAmount(partialTick);
        if (swim > 0 && !drenched.isPassenger()) {
            float angle = Mth.lerp(swim, 0, -10 - drenched.getXRot());
            pose.rotateAround(Axis.XP.rotationDegrees(angle), 0, drenched.getBbHeight() / (2 * scale), 0);
        }
    }

    private static final class DrenchedModel extends SkeletonModel<Drenched> {
        DrenchedModel(ModelPart root) {
            super(root);
            hat.visible = false;
        }

        public static LayerDefinition createBodyLayer() {
            var mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
            var root = mesh.getRoot();
            createDefaultSkeletonMesh(root);
            var head = root.getChild("head");
            var coral = CubeListBuilder.create().texOffs(33, 1).addBox(-4, -9, 0, 8, 9, 0);
            head.addOrReplaceChild("coral_left", coral, PartPose.offsetAndRotation(0, -8, 0, 0, Mth.PI / 4, 0));
            head.addOrReplaceChild("coral_right", coral, PartPose.offsetAndRotation(0, -8, 0, 0, -Mth.PI / 4, 0));
            return LayerDefinition.create(mesh, 128, 128);
        }

        @Override
        public void setupAnim(Drenched drenched, float swing, float amount, float age, float yaw, float pitch) {
            super.setupAnim(drenched, swing, amount, age, yaw, pitch);
            if (drenched.isPassenger()) {
                rightLeg.xRot = leftLeg.xRot = -1.4137167F;
                rightLeg.yRot = Mth.PI / 10;
                leftLeg.yRot = -rightLeg.yRot;
                rightLeg.zRot = Mth.PI / 40;
                leftLeg.zRot = -rightLeg.zRot;
                return;
            }

            if (swimAmount > 0) {
                float stroke = swimAmount * Mth.sin(0.1F * age);
                float reach = -Mth.PI * 4 / 5;
                rightArm.xRot = rotlerpRad(swimAmount, rightArm.xRot, reach) + 0.35F * stroke;
                leftArm.xRot = rotlerpRad(swimAmount, leftArm.xRot, reach) - 0.35F * stroke;
                rightArm.zRot = rotlerpRad(swimAmount, rightArm.zRot, -0.15F);
                leftArm.zRot = rotlerpRad(swimAmount, leftArm.zRot, 0.15F);
                leftLeg.xRot -= 0.55F * stroke;
                rightLeg.xRot += 0.55F * stroke;
                head.xRot = 0;
            }
        }
    }
}
