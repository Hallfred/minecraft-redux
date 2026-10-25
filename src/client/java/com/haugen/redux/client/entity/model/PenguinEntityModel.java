package com.haugen.redux.client.entity.model;

import com.haugen.redux.client.entity.animation.PenguinAnimations;
import com.haugen.redux.entity.PenguinEntity;
import com.haugen.redux.util.animation.AnimationMath;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AnimationState;


public final class PenguinEntityModel<T extends PenguinEntity> extends HierarchicalModel<T> {


    private static final String MAIN = "main";
    private static final String BODY = "body";
    private static final String HEAD = "head";
    private static final String BILL = "bill";
    private static final String EAR_PATCHES = "earPatches";
    private static final String LEFT_WING = "leftWing";
    private static final String RIGHT_WING = "rightWing";
    private static final String LEFT_LEG = "leftLeg";
    private static final String RIGHT_LEG = "rightLeg";

    private final ModelPart root;
    private final ModelPart main;
    private final ModelPart head;


    private final AnimationDefinition wingFlapAnimation;
    private final AnimationDefinition idleAnimation;
    private final AnimationDefinition idleWaterAnimation;
    private final AnimationDefinition walkAnimation;
    private final AnimationDefinition swimAnimation;


    public PenguinEntityModel(ModelPart root) {


        this.root = root;
        this.main = this.root.getChild(MAIN);
        ModelPart body = this.main.getChild(BODY);
        this.head = body.getChild(HEAD);
        ModelPart bill = this.head.getChild(BILL);
        ModelPart earPatches = this.head.getChild(EAR_PATCHES);
        ModelPart leftWing = body.getChild(LEFT_WING);
        ModelPart rightWing = body.getChild(RIGHT_WING);
        ModelPart leftLeg = this.main.getChild(LEFT_LEG);
        ModelPart rightLeg = this.main.getChild(RIGHT_LEG);


        this.wingFlapAnimation = PenguinAnimations.WING_FLAP;
        this.idleAnimation = PenguinAnimations.IDLE;
        this.idleWaterAnimation = PenguinAnimations.IDLE_WATER;
        this.walkAnimation = PenguinAnimations.WALK;
        this.swimAnimation = PenguinAnimations.SWIM;

    }

    public static LayerDefinition getTexturedModelData() {
        MeshDefinition modelData = new MeshDefinition();
        PartDefinition root = modelData.getRoot();

        root.addOrReplaceChild(MAIN, CubeListBuilder.create(), PartPose.offset(0.0F, 11.0F, 0.0F));
        PartDefinition main = root.getChild(MAIN);

        main.addOrReplaceChild(BODY, CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -12.0F, -4.0F, 10.0F, 12.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 12.0F, 0.0F));
        PartDefinition body = main.getChild(BODY);

        body.addOrReplaceChild(HEAD, CubeListBuilder.create().texOffs(29, 13).addBox(-4.0F, -5.0F, -3.0F, 8.0F, 5.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -12.0F, 0.0F));
        PartDefinition head = body.getChild(HEAD);

        head.addOrReplaceChild(BILL, CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -17.0F, -5.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 14.0F, 0.0F));
        head.addOrReplaceChild(EAR_PATCHES, CubeListBuilder.create().texOffs(0, 20).addBox(-5.0F, -2.0F, 1.0F, 10.0F, 3.0F, 8.0F, new CubeDeformation(0.1F)), PartPose.offset(0.0F, -4.0F, -4.0F));
        body.addOrReplaceChild(LEFT_WING, CubeListBuilder.create().texOffs(30, 25).addBox(0.0F, -1.0F, -2.0F, 1.0F, 9.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(5.0F, -10.0F, -1.0F));
        body.addOrReplaceChild(RIGHT_WING, CubeListBuilder.create().texOffs(30, 25).addBox(-1.0F, -1.0F, -2.0F, 1.0F, 9.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(-5.0F, -10.0F, -1.0F));
        main.addOrReplaceChild(LEFT_LEG, CubeListBuilder.create().texOffs(28, 0).addBox(-1.5F, 0.0F, -4.0F, 3.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(2.5F, 12.0F, 0.0F));
        main.addOrReplaceChild(RIGHT_LEG, CubeListBuilder.create().texOffs(28, 0).addBox(-1.5F, 0.0F, -4.0F, 3.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.5F, 12.0F, 0.0F));

        return LayerDefinition.create(modelData, 64, 64);
    }


    @Override
    public ModelPart root() {
        return this.root;
    }


    @Override

    public void setupAnim(T penguin, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch) {

        this.root().getAllParts().forEach(ModelPart::resetPose);

        this.updateKeyframeAnimations(penguin.wingFlapAnimationState, penguin.idleAnimationState, penguin.idleWaterAnimationState, limbSwing, limbSwingAmount, ageInTicks, penguin.isUnderWater(), penguin.isSwimming());
        this.animateSwimming(penguin.getSwimProgress(ageInTicks - penguin.tickCount));

    }

    private void updateKeyframeAnimations(
            AnimationState wingFlapAnimationState,
            AnimationState idleAnimationState,
            AnimationState idleWaterAnimationState,
            float limbSwing,
            float limbSwingAmount,
            float ageInTicks,
            boolean isUnderWater,
            boolean isSwimming
    ) {
        var timeMultiplier = isUnderWater ? 1.5F : 5.5F;
        var speedMultiplier = isUnderWater ? 4.0F : 4.5F;

        VersionedEntityModel.animate(this, this.wingFlapAnimation, wingFlapAnimationState, ageInTicks);
        VersionedEntityModel.animate(this, this.idleAnimation, idleAnimationState, ageInTicks);
        VersionedEntityModel.animate(this, this.idleWaterAnimation, idleWaterAnimationState, ageInTicks);

        if (isSwimming) {
            VersionedEntityModel.animateWalk(this, this.swimAnimation, limbSwing, limbSwingAmount, timeMultiplier, speedMultiplier);
        } else {
            VersionedEntityModel.animateWalk(this, this.walkAnimation, limbSwing, limbSwingAmount, timeMultiplier, speedMultiplier);
        }
    }

    private void animateSwimming(final float swimProgress) {
        this.main.xRot = Mth.lerp(swimProgress, 0.0F, AnimationMath.toRadians(90.0F));
        this.main.y = Mth.lerp(swimProgress, 11.0F, 21.0F);
        this.main.z = Mth.lerp(swimProgress, 0.0F, -5.0F);

        this.head.xRot = Mth.lerp(swimProgress, 0.0F, AnimationMath.toRadians(-90.0F));
        this.head.y = Mth.lerp(swimProgress, -12.0F, -16.0F);
        this.head.z = Mth.lerp(swimProgress, 0.0F, -2.0F);
    }
}