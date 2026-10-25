package com.haugen.redux.client.entity.nautilus;

import com.haugen.redux.content.ocean.NautilusContent;
import com.haugen.redux.registry.ReduxEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screens.MenuScreens;

/**
 * Client registrations for Nautilus models, renderers, and inventory screens.
 */
public final class NautilusRendering {
    private NautilusRendering() {
    }

    public static void register() {
        NautilusLayers.register();
        EntityRendererRegistry.register(ReduxEntities.NAUTILUS, NautilusRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.ZOMBIE_NAUTILUS, ZombieNautilusRenderer::new);
        MenuScreens.register(NautilusContent.MENU, NautilusInventoryScreen::new);
    }
}
