package com.haugen.redux.client.content.mobs;

import com.haugen.redux.client.MinecraftReduxClient;
import com.haugen.redux.client.event.ClientSetupEvent;
import com.haugen.redux.client.event.RegisterEntityLayersEvent;
import com.haugen.redux.client.event.RegisterEntityRenderersEvent;
import com.haugen.redux.client.event.RegisterRenderLayersEvent;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public final class MobsRendering {
    @Environment(EnvType.CLIENT)
    public static void register() {
        MinecraftReduxClient.init();
        initEvents();
    }

    private static void initEvents() {
        ClientSetupEvent.EVENT.invoke(new ClientSetupEvent(Runnable::run));
        RegisterEntityRenderersEvent.EVENT.invoke(new RegisterEntityRenderersEvent(EntityRendererRegistry::register));
        RegisterEntityLayersEvent.EVENT.invoke(new RegisterEntityLayersEvent((type, supplier) -> EntityModelLayerRegistry.registerModelLayer(type, supplier::get)));

        RegisterRenderLayersEvent.EVENT.invoke(new RegisterRenderLayersEvent(BlockRenderLayerMap.INSTANCE::putFluid, BlockRenderLayerMap.INSTANCE::putBlock));

    }
}

