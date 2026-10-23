package com.haugen.redux.client.entity.model;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.Vulture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;


public class VultureModel extends GeoModel<Vulture> {
    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getModelResource(Vulture vulture) {
        if (vulture.isBaby()) {
            return ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, "geo/entity/vulture_baby.geo.json");
        }
        return ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, "geo/entity/vulture.geo.json");
    }

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getTextureResource(Vulture vulture) {
        if (vulture.isBaby()) {
            return ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, "textures/entity/vulture/vulture_baby.png");
        }
        return ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, "textures/entity/vulture.png");
    }

    @Override
    public ResourceLocation getAnimationResource(Vulture vulture) {
        if (vulture.isBaby()) {
            return ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, "animations/entity/vulture_baby.animation.json");
        }
        return ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, "animations/entity/vulture.animation.json");
    }

    @Override
    public void setCustomAnimations(Vulture entity, long instanceId, AnimationState<Vulture> animationState) {
        super.setCustomAnimations(entity, instanceId, animationState);

        if (animationState == null) return;

        EntityModelData extraDataOfType = animationState.getData(DataTickets.ENTITY_MODEL_DATA);

        this.getBone("neck").ifPresent(head -> {
            head.setRotX(head.getRotX() + extraDataOfType.headPitch() * Mth.DEG_TO_RAD);
            head.setRotY(head.getRotY() + extraDataOfType.netHeadYaw() * Mth.DEG_TO_RAD);
            head.resetStateChanges();
        });
    }
}
