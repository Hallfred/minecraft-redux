package com.haugen.redux.content.village;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class VillageProperty {
    private static final TagKey<Item> VALUABLES = TagKey.create(Registries.ITEM, MinecraftRedux.id("village_valuables"));
    private static final int WITNESS_RANGE = 12;
    private static final int THEFT_GOSSIP = 10;

    public static boolean isVillageLoot(ResourceKey<LootTable> table) {
        if (table == null) return false;
        var id = table.location();
        return switch (id.getNamespace()) {
            case "minecraft" -> id.getPath().startsWith("chests/village/");
            case MinecraftRedux.MOD_ID -> id.getPath().startsWith("chests/village/")
                    || id.getPath().startsWith("village/treasure/");
            default -> false;
        };
    }

    public static ItemStack markGeneratedStack(ItemStack stack, Container container) {
        if (container instanceof Source source && source.redux$propertyId() != null && stack.is(VALUABLES)) {
            stack.set(ReduxDataComponents.VILLAGE_PROPERTY, source.redux$propertyId());
        }
        return stack;
    }

    public static int count(Container contents, UUID propertyId) {
        if (propertyId == null) return 0;
        int total = 0;
        for (int i = 0; i < contents.getContainerSize(); i++) {
            ItemStack stack = contents.getItem(i);
            if (propertyId.equals(stack.get(ReduxDataComponents.VILLAGE_PROPERTY))) total += stack.getCount();
        }
        return total;
    }

    public static void clearMark(ItemStack stack) {
        if (stack.has(ReduxDataComponents.VILLAGE_PROPERTY)) stack.remove(ReduxDataComponents.VILLAGE_PROPERTY);
    }

    public static Villager findWitness(ServerPlayer player, BlockEntity source) {
        BlockPos pos = source.getBlockPos();
        Vec3 center = Vec3.atCenterOf(pos);
        var level = player.serverLevel();
        Villager nearest = null;
        double nearestDistance = WITNESS_RANGE * WITNESS_RANGE;
        for (Villager villager : level.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(WITNESS_RANGE))) {
            double distance = villager.distanceToSqr(center);
            if (distance >= nearestDistance || villager.distanceToSqr(player) > WITNESS_RANGE * WITNESS_RANGE
                    || !villager.isAlive() || villager.isSleeping()) continue;
            var towardsPlayer = player.getEyePosition().subtract(villager.getEyePosition()).normalize();
            if (villager.getViewVector(1.0F).dot(towardsPlayer) < 0.5 || !villager.hasLineOfSight(player)) continue;
            var hit = level.clip(new ClipContext(villager.getEyePosition(), center, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, villager));
            if (hit.getType() != HitResult.Type.MISS && !hit.getBlockPos().equals(pos)) continue;
            nearest = villager;
            nearestDistance = distance;
        }
        return nearest;
    }

    public static void recordTheft(ServerPlayer player, Villager witness) {
        if (witness != null) witness.getGossips().add(player.getUUID(), GossipType.MINOR_NEGATIVE, THEFT_GOSSIP);
    }

    public interface Source {
        UUID redux$propertyId();
        void redux$setPropertyId(UUID id);
    }

    private VillageProperty() {}
}
