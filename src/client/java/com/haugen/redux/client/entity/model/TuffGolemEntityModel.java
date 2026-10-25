package com.haugen.redux.client.entity.model;

import com.haugen.redux.client.entity.model.animation.KeyframeModelAnimator;
import com.haugen.redux.entity.TuffGolemEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

public final class TuffGolemEntityModel<T extends TuffGolemEntity> extends HierarchicalModel<T> {
    private static final String MODEL_PART_BODY = "body";
    private static final String MODEL_PART_NOSE = "nose";
    private static final String MODEL_PART_FRONT_CLOTH = "frontCloth";
    private static final String MODEL_PART_BACK_CLOTH = "backCloth";
    private static final String MODEL_PART_CLOTH_STAND = "clothStand";
    private static final String MODEL_PART_LEFT_ARM = "leftArm";
    private static final String MODEL_PART_RIGHT_ARM = "rightArm";
    private static final String MODEL_PART_LEFT_LEG = "leftLeg";
    private static final String MODEL_PART_RIGHT_LEG = "rightLeg";

    private final ModelPart root;

    public TuffGolemEntityModel(ModelPart root) {

        this.root = root;
        ModelPart body = this.root.getChild(MODEL_PART_BODY);
        ModelPart nose = body.getChild(MODEL_PART_NOSE);
        ModelPart frontCloth = body.getChild(MODEL_PART_FRONT_CLOTH);
        ModelPart backCloth = body.getChild(MODEL_PART_BACK_CLOTH);
        ModelPart clothStand = body.getChild(MODEL_PART_CLOTH_STAND);
        ModelPart leftArm = body.getChild(MODEL_PART_LEFT_ARM);
        ModelPart rightArm = body.getChild(MODEL_PART_RIGHT_ARM);
        ModelPart leftLeg = this.root.getChild(MODEL_PART_LEFT_LEG);
        ModelPart rightLeg = this.root.getChild(MODEL_PART_RIGHT_LEG);
    }

    public static LayerDefinition getTexturedModelData() {
        MeshDefinition modelData = new MeshDefinition();
        PartDefinition root = modelData.getRoot();

        root.addOrReplaceChild(MODEL_PART_BODY, CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -12.0F, -4.0F, 8.0F, 13.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 19.0F, 0.0F));

        PartDefinition body = root.getChild(MODEL_PART_BODY);
        body.addOrReplaceChild(MODEL_PART_NOSE, CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -7.0F, -4.0F));
        body.addOrReplaceChild(MODEL_PART_FRONT_CLOTH, CubeListBuilder.create().texOffs(36, 4).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 6.0F, 4.0F, new CubeDeformation(0.02F)), PartPose.offset(0.0F, -4.0F, -4.0F));
        body.addOrReplaceChild(MODEL_PART_BACK_CLOTH, CubeListBuilder.create().texOffs(40, 18).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 6.0F, 4.0F, new CubeDeformation(0.02F)), PartPose.offset(0.0F, -4.0F, 0.0F));
        body.addOrReplaceChild(MODEL_PART_CLOTH_STAND, CubeListBuilder.create().texOffs(0, 35).addBox(-4.0F, 0.0F, -4.0F, 8.0F, 5.0F, 7.0F, new CubeDeformation(0.01F)), PartPose.offset(0.0F, -4.0F, 0.0F));
        body.addOrReplaceChild(MODEL_PART_LEFT_ARM, CubeListBuilder.create().texOffs(0, 21).addBox(-1.0F, -2.0F, -2.0F, 2.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(-5.0F, -4.0F, 0.0F));
        body.addOrReplaceChild(MODEL_PART_RIGHT_ARM, CubeListBuilder.create().texOffs(0, 21).mirror(true).addBox(0.0F, -2.0F, -2.0F, 2.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(4.0F, -4.0F, 0.0F));

        root.addOrReplaceChild(MODEL_PART_LEFT_LEG, CubeListBuilder.create().texOffs(12, 21).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(-0.0005F)), PartPose.offset(-2.0F, 19.0F, 0.0F));
        root.addOrReplaceChild(MODEL_PART_RIGHT_LEG, CubeListBuilder.create().texOffs(12, 21).mirror(true).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(-0.0005F)), PartPose.offset(2.0F, 19.0F, 0.0F));

        return LayerDefinition.create(modelData, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override

    public void setupAnim(T tuffGolem, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch) {

        var movementAnimation = tuffGolem.getMovementAnimation();
        var animations = tuffGolem.getTrackedAnimations();
        var animationContextTracker = tuffGolem.getAnimationContextTracker();
        var currentTick = tuffGolem.tickCount;
        var animationSpeedModifier = 1.0F;

        this.root().getAllParts().forEach(ModelPart::resetPose);
        KeyframeModelAnimator.updateMovementKeyframeAnimations(this, movementAnimation, limbAngle, limbDistance, 4.0F * tuffGolem.getMovementSpeedModifier(), 4.0F * tuffGolem.getMovementSpeedModifier(), animationSpeedModifier);
        KeyframeModelAnimator.updateKeyframeAnimations(this, animationContextTracker, animations, currentTick, animationProgress, animationSpeedModifier);
    }
}