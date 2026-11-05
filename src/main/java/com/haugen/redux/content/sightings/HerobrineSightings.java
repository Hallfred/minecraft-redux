package com.haugen.redux.content.sightings;

import com.haugen.redux.entity.Herobrine;
import com.haugen.redux.registry.ReduxEntities;
import com.haugen.redux.util.EntityQueries;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Persistent, per-player online cooldowns; sleeping and restarting cannot accelerate sightings.
 */
public final class HerobrineSightings extends SavedData {
    private static final int MIN_SECONDS = 4 * 60 * 60;
    private static final int EXTRA_SECONDS = 4 * 60 * 60;
    private static final Factory<HerobrineSightings> FACTORY = new Factory<>(HerobrineSightings::new,
            HerobrineSightings::load, null);
    private final Object2IntOpenHashMap<UUID> cooldowns = new Object2IntOpenHashMap<>();

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0 || server.getPlayerList().getPlayers().isEmpty()) return;
            HerobrineSightings data = server.overworld().getDataStorage()
                    .computeIfAbsent(FACTORY, "minecraft-redux-herobrine");
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (!player.isAlive() || player.isSpectator() || player.isCreative()
                        || player.isSleeping() || player.serverLevel().dimension() != Level.OVERWORLD) continue;
                int remaining = data.cooldowns.getOrDefault(player.getUUID(), -1);
                if (remaining < 0) remaining = MIN_SECONDS + player.getRandom().nextInt(EXTRA_SECONDS + 1);
                if (remaining > 0) {
                    data.cooldowns.put(player.getUUID(), remaining - 1);
                } else {
                    boolean appeared = trySighting(player);
                    data.cooldowns.put(player.getUUID(), appeared
                            ? MIN_SECONDS + player.getRandom().nextInt(EXTRA_SECONDS + 1) : 60);
                }
                data.setDirty();
            }
        });
    }

    private static boolean trySighting(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (!player.onGround() || !level.canSeeSky(player.blockPosition())) return false;
        if (EntityQueries.hasAtLeast(level, Herobrine.class, player.getBoundingBox().inflate(192), 1)) return false;
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2;
            double distance = 48 + player.getRandom().nextDouble() * 24;
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
            // Never load or generate terrain for a sighting.
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            BlockPos feet = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            BlockState ground = level.getBlockState(feet.below());
            if (Math.abs(feet.getY() - player.getY()) > 12
                    || !level.getWorldBorder().isWithinBounds(feet)
                    || !ground.isCollisionShapeFullBlock(level, feet.below())
                    || !level.getFluidState(feet).isEmpty() || !level.getFluidState(feet.above()).isEmpty()) continue;
            Vec3 position = Vec3.atBottomCenterOf(feet);
            Vec3 direction = position.add(0, 1.62, 0).subtract(player.getEyePosition()).normalize();
            double facing = player.getViewVector(1).dot(direction);
            // In the player's peripheral view, never materializing under their crosshair.
            if (facing < 0.25 || facing > 0.85) continue;
            if (level.players().stream().anyMatch(other -> !other.isSpectator()
                    && other.distanceToSqr(position) < 40 * 40)) continue;
            Herobrine apparition = ReduxEntities.HEROBRINE.create(level);
            if (apparition == null) return false;
            apparition.setPos(position);
            if (!level.noCollision(apparition) || !player.hasLineOfSight(apparition)) continue;
            apparition.watch(player);
            return level.addFreshEntity(apparition);
        }
        return false;
    }

    private static HerobrineSightings load(CompoundTag tag, HolderLookup.Provider registries) {
        HerobrineSightings data = new HerobrineSightings();
        CompoundTag players = tag.getCompound("Players");
        for (String key : players.getAllKeys()) {
            try {
                data.cooldowns.put(UUID.fromString(key), Math.max(0, players.getInt(key)));
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed player IDs without invalidating everybody else's cooldowns.
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag players = new CompoundTag();
        for (var iterator = cooldowns.object2IntEntrySet().fastIterator(); iterator.hasNext();) {
            var entry = iterator.next();
            players.putInt(entry.getKey().toString(), entry.getIntValue());
        }
        tag.put("Players", players);
        return tag;
    }
}
