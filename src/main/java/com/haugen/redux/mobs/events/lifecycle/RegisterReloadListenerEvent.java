package com.haugen.redux.mobs.events.lifecycle;

import com.haugen.redux.mobs.events.base.EventHandler;
import java.util.function.BiConsumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;

/**
 * Event related is code based on The Bumblezone/Resourceful Lib mods with permissions from the authors
 *
 * @author TelepathicGrunt
 * <a href="https://github.com/TelepathicGrunt/Bumblezone">https://github.com/TelepathicGrunt/Bumblezone</a>
 * @author ThatGravyBoat
 * <a href="https://github.com/Team-Resourceful/ResourcefulLib">https://github.com/Team-Resourceful/ResourcefulLib</a>
 */
public record RegisterReloadListenerEvent(BiConsumer<ResourceLocation, PreparableReloadListener> registrar)
{
	public static final EventHandler<RegisterReloadListenerEvent> EVENT = new EventHandler<>();

	public void register(ResourceLocation id, PreparableReloadListener listener) {
		registrar.accept(id, listener);
	}
}
