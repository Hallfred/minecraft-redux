package com.haugen.redux.client.mobs;

import com.haugen.redux.client.mobs.events.RegisterEntityLayersEvent;
import com.haugen.redux.client.mobs.events.RegisterEntityRenderersEvent;
import com.haugen.redux.client.mobs.events.RegisterParticlesEvent;

import com.haugen.redux.client.mobs.events.RegisterRenderLayersEvent;
import com.haugen.redux.mobs.init.FriendsAndFoesBlocks;

import com.haugen.redux.client.mobs.init.FriendsAndFoesEntityModelLayers;
import com.haugen.redux.client.mobs.init.FriendsAndFoesEntityRenderers;
import com.haugen.redux.mobs.init.FriendsAndFoesParticleTypes;
import com.haugen.redux.client.mobs.particle.FreezingTotemParticle;
import com.haugen.redux.client.mobs.particle.IllusionTotemParticle;
import com.haugen.redux.client.mobs.util.TotemEffects;
import com.haugen.redux.mobs.network.packet.TotemEffectPacket;
import net.minecraft.client.renderer.RenderType;

public final class FriendsAndFoesClient
{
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
