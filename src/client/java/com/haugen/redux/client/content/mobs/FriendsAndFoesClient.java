package com.haugen.redux.client.content.mobs;

import com.haugen.redux.client.event.RegisterEntityLayersEvent;
import com.haugen.redux.client.event.RegisterEntityRenderersEvent;
import com.haugen.redux.client.event.RegisterParticlesEvent;
import com.haugen.redux.client.event.RegisterRenderLayersEvent;
import com.haugen.redux.client.particle.FreezingTotemParticle;
import com.haugen.redux.client.particle.IllusionTotemParticle;
import com.haugen.redux.client.registry.FriendsAndFoesEntityModelLayers;
import com.haugen.redux.client.registry.FriendsAndFoesEntityRenderers;
import com.haugen.redux.client.util.TotemEffects;
import com.haugen.redux.network.packet.TotemEffectPacket;
import com.haugen.redux.registry.FriendsAndFoesBlocks;
import com.haugen.redux.registry.FriendsAndFoesParticleTypes;
import net.minecraft.client.renderer.RenderType;

public final class FriendsAndFoesClient {
    public static void init() {
        TotemEffectPacket.registerClientHandler(TotemEffects::handle);
        RegisterParticlesEvent.EVENT.addListener(event -> {
            event.register(FriendsAndFoesParticleTypes.TOTEM_OF_FREEZING.get(), FreezingTotemParticle.Factory::new);
            event.register(FriendsAndFoesParticleTypes.TOTEM_OF_ILLUSION.get(), IllusionTotemParticle.Factory::new);
        });
        RegisterEntityRenderersEvent.EVENT.addListener(FriendsAndFoesEntityRenderers::registerEntityRenderers);

        RegisterRenderLayersEvent.EVENT.addListener(event -> event.register(RenderType.cutout(),
                FriendsAndFoesBlocks.BUTTERCUP.get(), FriendsAndFoesBlocks.POTTED_BUTTERCUP.get()));

        RegisterEntityLayersEvent.EVENT.addListener(FriendsAndFoesEntityModelLayers::registerEntityLayers);
    }
}
