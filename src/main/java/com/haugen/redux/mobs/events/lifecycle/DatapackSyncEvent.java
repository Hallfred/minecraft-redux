package com.haugen.redux.mobs.events.lifecycle;

import com.haugen.redux.mobs.events.base.EventHandler;
import net.minecraft.server.level.ServerPlayer;

/**
 * Event related is code based on The Bumblezone/Resourceful Lib mods with permissions from the authors
 *
 * @author TelepathicGrunt
 * <a href="https://github.com/TelepathicGrunt/Bumblezone">https://github.com/TelepathicGrunt/Bumblezone</a>
 * @author ThatGravyBoat
 * <a href="https://github.com/Team-Resourceful/ResourcefulLib">https://github.com/Team-Resourceful/ResourcefulLib</a>
 */
public record DatapackSyncEvent(ServerPlayer player)
{
	public static final EventHandler<DatapackSyncEvent> EVENT = new EventHandler<>();
}
