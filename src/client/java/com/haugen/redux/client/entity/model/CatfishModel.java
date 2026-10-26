package com.haugen.redux.client.entity.model;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.Catfish;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.model.GeoModel;


public class CatfishModel extends GeoModel<Catfish> {
    @Override
    public ResourceLocation getModelResource(Catfish catfish) {
        return ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, "geo/entity/catfish.geo.json");
    }

    @Override
    public @NotNull ResourceLocation getTextureResource(Catfish catfish) {
        return ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, "textures/entity/catfish.png");
    }

    @Override
    public ResourceLocation getAnimationResource(Catfish catfish) {
        return ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, "animations/entity/catfish.animation.json");
    }
}
