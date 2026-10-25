package com.haugen.redux.client.entity.renderer;

import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SquidRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Squid;

/**
 * Replaces the base squid's visuals while retaining vanilla behavior and animation.
 */
public final class ReduxSquidRenderer extends SquidRenderer<Squid> {
    private static final ModelLayerLocation MODEL_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("minecraft-redux", "squid"), "main");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "minecraft-redux", "textures/entity/squid.png");

    public ReduxSquidRenderer(EntityRendererProvider.Context context) {
        super(context, new ReduxSquidModel<>(context.bakeLayer(MODEL_LAYER)));
    }

    /**
     * Call once from the existing ClientModInitializer.onInitializeClient().
     */
    public static void register() {
        EntityModelLayerRegistry.registerModelLayer(MODEL_LAYER, ReduxSquidModel::createBodyLayer);
        EntityRendererRegistry.register(EntityType.SQUID, ReduxSquidRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(Squid squid) {
        return TEXTURE;
    }
}
