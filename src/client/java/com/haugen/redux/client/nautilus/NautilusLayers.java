package com.haugen.redux.client.nautilus;

import com.haugen.redux.MinecraftRedux;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;

public final class NautilusLayers {
    public static final ModelLayerLocation NAUTILUS = layer("main");
    public static final ModelLayerLocation NAUTILUS_BABY = layer("baby");
    public static final ModelLayerLocation NAUTILUS_ARMOR = layer("armor");
    public static final ModelLayerLocation NAUTILUS_SADDLE = layer("saddle");

    private static ModelLayerLocation layer(String part) {
        return new ModelLayerLocation(MinecraftRedux.id("nautilus"), part);
    }

    public static void register() {
        EntityModelLayerRegistry.registerModelLayer(NAUTILUS, NautilusModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(NAUTILUS_BABY, NautilusModel::createBabyBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(NAUTILUS_ARMOR, NautilusModel::createBodyArmorLayer);
        EntityModelLayerRegistry.registerModelLayer(NAUTILUS_SADDLE, NautilusModel::createSaddleLayer);
    }
}
