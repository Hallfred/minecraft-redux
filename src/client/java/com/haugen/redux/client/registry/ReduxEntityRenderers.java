package com.haugen.redux.client.registry;

import com.google.common.collect.ImmutableMap;
import com.haugen.redux.client.entity.renderer.*;
import com.haugen.redux.client.event.RegisterEntityRenderersEvent;
import com.haugen.redux.entity.PlayerIllusionEntity;
import com.haugen.redux.registry.ReduxEntities;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.resources.PlayerSkin;

import java.util.Map;

/**
 * @see EntityRenderers
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class ReduxEntityRenderers {

    private static final Map<PlayerSkin.Model, EntityRendererProvider<PlayerIllusionEntity>> PLAYER_ILLUSION_RENDERER_FACTORIES = Map.of(
            PlayerSkin.Model.WIDE,
            (EntityRendererProvider) context -> new PlayerIllusionEntityRenderer(context, false),
            PlayerSkin.Model.SLIM,
            (EntityRendererProvider) context -> new PlayerIllusionEntityRenderer(context, true)
    );

    private ReduxEntityRenderers() {
    }

    public static void registerEntityRenderers(RegisterEntityRenderersEvent event) {
        event.register(ReduxEntities.BARNACLE.get(), BarnacleEntityRenderer::new);
        event.register(ReduxEntities.PENGUIN.get(), PenguinEntityRenderer::new);

        event.register(ReduxEntities.COPPER_GOLEM.get(), CopperGolemEntityRenderer::new);

        event.register(ReduxEntities.CRAB.get(), CrabEntityRenderer::new);
        event.register(ReduxEntities.GLARE.get(), GlareEntityRenderer::new);
        event.register(ReduxEntities.ICEOLOGER.get(), IceologerEntityRenderer::new);
        event.register(ReduxEntities.ICE_CHUNK.get(), IceologerIceChunkRenderer::new);
        event.register(ReduxEntities.ILLUSIONER.get(), IllusionerEntityRenderer::new);
        event.register(ReduxEntities.ILLAGER_HUNTER.get(), IllagerHunterRenderer::new);
        event.register(ReduxEntities.RASCAL.get(), RascalEntityRenderer::new);
        event.register(ReduxEntities.TUFF_GOLEM.get(), TuffGolemEntityRenderer::new);
        event.register(ReduxEntities.WILDFIRE.get(), WildfireEntityRenderer::new);
    }

    public static Map<PlayerSkin.Model, EntityRenderer<? extends PlayerIllusionEntity>> reloadPlayerIllusionRenderers(EntityRendererProvider.Context ctx) {
        ImmutableMap.Builder builder = ImmutableMap.builder();
        PLAYER_ILLUSION_RENDERER_FACTORIES.forEach((model, factory) -> {
            try {
                builder.put(model, factory.create(ctx));
            } catch (Exception exception) {
                throw new IllegalArgumentException("Failed to create player illusion model for " + model, exception);
            }
        });
        return builder.build();
    }
}
