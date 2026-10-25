package com.haugen.redux.client.entity.model;

import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.world.entity.AnimationState;


public class VersionedEntityModel {

    public static void animate(HierarchicalModel<?> entityModel, AnimationDefinition animation, AnimationState animationState, float ageInTicks) {
        animate(entityModel, animation, animationState, ageInTicks, 1.0F);
    }

    public static void animate(HierarchicalModel<?> entityModel, AnimationDefinition animation, AnimationState animationState, float ageInTicks, float speedMultiplier) {
        entityModel.animate(animationState, animation, ageInTicks, speedMultiplier);
    }


    public static void animateWalk(HierarchicalModel<?> entityModel, AnimationDefinition animation, float limbSwing, float limbSwingAmount, float timeMultiplier, float speedMultiplier) {
        entityModel.animateWalk(animation, limbSwing, limbSwingAmount, timeMultiplier, speedMultiplier);
    }

}
