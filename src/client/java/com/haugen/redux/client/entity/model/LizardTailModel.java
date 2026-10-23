package com.haugen.redux.client.entity.model;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.LizardTail;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;


public class LizardTailModel extends GeoModel<LizardTail> {
    public static final ResourceLocation[] TEXTURE_LOCATIONS = new ResourceLocation[]{
            ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, "textures/entity/lizard/green_tail.png"),
            ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, "textures/entity/lizard/brown_tail.png"),
            ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, "textures/entity/lizard/beardie_tail.png"),
            ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, "textures/entity/lizard/leopard_gecko_tail.png"),
    };

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getModelResource(LizardTail lizard) {
        return ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, "geo/entity/lizard_tail.geo.json");
    }

    @Override
    @SuppressWarnings("removal")
    public ResourceLocation getTextureResource(LizardTail lizard) {
        return TEXTURE_LOCATIONS[lizard.getVariant()];
    }

    @SuppressWarnings("unused")
    @Override
    public ResourceLocation getAnimationResource(LizardTail lizard) {
        return ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, "animations/entity/lizard_tail.animation.json");
    }
}
