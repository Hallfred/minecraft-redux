package com.haugen.redux.client.content.mobs;

import com.haugen.redux.client.MinecraftReduxClient;
import com.haugen.redux.client.event.RegisterEntityLayersEvent;
import com.haugen.redux.client.event.RegisterEntityRenderersEvent;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public final class MobsRendering {
    @Environment(EnvType.CLIENT)
    public static void register() {
        MinecraftReduxClient.init();
        initEvents();
    }

    private static void initEvents() {
        com.haugen.redux.client.registry.ReduxEntityRenderers.registerEntityRenderers(new RegisterEntityRenderersEvent(EntityRendererRegistry::register));
        com.haugen.redux.client.registry.ReduxEntityModelLayers.registerEntityLayers(new RegisterEntityLayersEvent((type, supplier) -> EntityModelLayerRegistry.registerModelLayer(type, supplier::get)));

    }
}

