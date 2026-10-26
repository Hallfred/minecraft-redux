package com.haugen.redux.entity.ai.brain.sensor;

import com.google.common.collect.ImmutableSet;
import com.haugen.redux.entity.CopperGolemEntity;
import com.haugen.redux.registry.FriendsAndFoesMemoryModuleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Set;
import java.util.function.Predicate;

public class CopperGolemSpecificSensor extends Sensor<CopperGolemEntity> {
    private static final Predicate<Player> NOTICEABLE_PLAYER_FILTER = (player) -> {
        ItemStack itemStack = player.getItemInHand(InteractionHand.MAIN_HAND);
        Item itemInHand = itemStack.getItem();

        return itemInHand instanceof AxeItem && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player);
    };
    private static final UniformInt AVOID_MEMORY_DURATION = TimeUtil.rangeOfSeconds(5, 10);

    @Override
    public Set<MemoryModuleType<?>> requires() {
        return ImmutableSet.of(MemoryModuleType.AVOID_TARGET);
    }

    @Override
    protected void doTick(ServerLevel world, CopperGolemEntity copperGolem) {
        Brain<?> brain = copperGolem.getBrain();

        if (!copperGolem.isWaxed() || brain.checkMemory(MemoryModuleType.AVOID_TARGET, MemoryStatus.VALUE_PRESENT)) {
            return;
        }

        Player nearest = null;
        double nearestDistance = 16.0 * 16.0;
        for (Player player : world.players()) {
            if (!NOTICEABLE_PLAYER_FILTER.test(player)) continue;
            double distance = copperGolem.distanceToSqr(player);
            if (distance < nearestDistance) {
                nearest = player;
                nearestDistance = distance;
            }
        }

        if (nearest == null) {
            return;
        }

        brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
        brain.eraseMemory(MemoryModuleType.WALK_TARGET);
        brain.eraseMemory(FriendsAndFoesMemoryModuleTypes.COPPER_GOLEM_BUTTON_POS.get());
        brain.setMemoryWithExpiry(MemoryModuleType.AVOID_TARGET, nearest, AVOID_MEMORY_DURATION.sample(copperGolem.getRandom()));
    }
}

