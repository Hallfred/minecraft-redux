package com.haugen.redux.event.lifecycle;

import com.haugen.redux.event.base.EventHandler;
import net.minecraft.world.level.block.Block;

public record RegisterFlammabilityEvent(Registrar registrar) {
    public static final EventHandler<RegisterFlammabilityEvent> EVENT = new EventHandler<>();

    public void register(Block block, int igniteOdds, int burnOdds) {
        registrar.register(block, igniteOdds, burnOdds);
    }

    @FunctionalInterface
    public interface Registrar {
        void register(Block block, int igniteOdds, int burnOdds);
    }
}
