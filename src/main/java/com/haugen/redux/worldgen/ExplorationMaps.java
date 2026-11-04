package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Explorer-map loot must never run a synchronous structure search while a container is opening. */
public final class ExplorationMaps {
    private static final Map<MinecraftServer, Store> STORES = new IdentityHashMap<>();
    static final SavedData.Factory<Store> FACTORY = new SavedData.Factory<>(Store::new, Store::load, null);

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            var store = store(server);
            store.requests.forEach((id, request) -> {
                var level = server.getLevel(request.dimension);
                if (!request.done && level != null) store.queue(level, id, request);
            });
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            var store = STORES.remove(server);
            if (store != null) List.copyOf(store.active.values()).forEach(search -> search.result().cancel(false));
        });
    }

    public static ItemStack create(ServerLevel level, BlockPos origin, TagKey<Structure> destination,
                                   Holder<MapDecorationType> decoration, byte zoom, int radius, boolean skipKnown) {
        if (level.registryAccess().registryOrThrow(Registries.STRUCTURE).getTag(destination).isEmpty()) {
            return new ItemStack(Items.MAP);
        }
        var stack = MapItem.create(level, origin.getX(), origin.getZ(), zoom, true, true);
        var id = stack.get(DataComponents.MAP_ID);
        // A pending map must not trigger ordinary terrain exploration while its target is unknown.
        level.setMapData(id, level.getMapData(id).locked());
        var request = new Request(level.dimension(), origin.immutable(), destination.location(),
                decoration.unwrapKey().orElseThrow().location(), zoom, radius, skipKnown);
        var store = store(level.getServer());
        store.requests.put(id.id(), request);
        store.setDirty();
        store.queue(level, id.id(), request);
        return stack;
    }

    /** Loot filling copies/splits stacks, so resolve by persistent map ID, never by the original stack reference. */
    public static void update(ItemStack stack, Level level) {
        var id = stack.get(DataComponents.MAP_ID);
        if (!(level instanceof ServerLevel serverLevel) || id == null) return;
        var store = store(serverLevel.getServer());
        var request = store.requests.get(id.id());
        if (request == null) return;
        if (request.done) {
            if (request.target != null) {
                var decoration = level.registryAccess().registryOrThrow(Registries.MAP_DECORATION_TYPE)
                        .getHolder(ResourceKey.create(Registries.MAP_DECORATION_TYPE, request.decoration));
                decoration.ifPresent(holder -> MapItemSavedData.addTargetDecoration(stack, request.target, "+", holder));
            }
        } else {
            var originLevel = serverLevel.dimension().equals(request.dimension) ? serverLevel
                    : serverLevel.getServer().getLevel(request.dimension);
            if (originLevel != null) store.queue(originLevel, id.id(), request);
        }
    }

    private static Store store(MinecraftServer server) {
        return STORES.computeIfAbsent(server, key -> server.overworld().getDataStorage()
                .computeIfAbsent(FACTORY, "redux_exploration_maps"));
    }

    private static final class Request {
        private final ResourceKey<Level> dimension;
        private final BlockPos origin;
        private final ResourceLocation destination, decoration;
        private final byte zoom;
        private final int radius;
        private final boolean skipKnown;
        private boolean done;
        private BlockPos target;

        private Request(ResourceKey<Level> dimension, BlockPos origin, ResourceLocation destination,
                        ResourceLocation decoration, byte zoom, int radius, boolean skipKnown) {
            this.dimension = dimension;
            this.origin = origin;
            this.destination = destination;
            this.decoration = decoration;
            this.zoom = zoom;
            this.radius = radius;
            this.skipKnown = skipKnown;
        }

        private CompoundTag save(int id) {
            var tag = new CompoundTag();
            tag.putInt("id", id);
            tag.putString("dimension", dimension.location().toString());
            tag.putLong("origin", origin.asLong());
            tag.putString("destination", destination.toString());
            tag.putString("decoration", decoration.toString());
            tag.putByte("zoom", zoom);
            tag.putInt("radius", radius);
            tag.putBoolean("skipKnown", skipKnown);
            tag.putBoolean("done", done);
            if (target != null) tag.putLong("target", target.asLong());
            return tag;
        }

        private static Request load(CompoundTag tag) {
            var request = new Request(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("dimension"))),
                    BlockPos.of(tag.getLong("origin")), ResourceLocation.parse(tag.getString("destination")),
                    ResourceLocation.parse(tag.getString("decoration")), tag.getByte("zoom"), tag.getInt("radius"), tag.getBoolean("skipKnown"));
            request.done = tag.getBoolean("done");
            if (tag.contains("target")) request.target = BlockPos.of(tag.getLong("target"));
            return request;
        }
    }

    static final class Store extends SavedData {
        private final Map<Integer, Request> requests = new HashMap<>();
        private final Map<Integer, StructureLocateSearch.Search> active = new HashMap<>();

        private void queue(ServerLevel level, int id, Request request) {
            if (active.containsKey(id)) return;
            var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                    .getTag(TagKey.create(Registries.STRUCTURE, request.destination));
            if (structures.isEmpty()) {
                finish(level, id, request, null);
                return;
            }
            var search = StructureLocateSearch.start(level, structures.get(), request.origin, request.radius, request.skipKnown);
            active.put(id, search);
            search.result().whenComplete((found, failure) -> {
                active.remove(id);
                // Preserve pending requests on shutdown so the next session can resume them.
                if (search.result().isCancelled()) return;
                if (failure != null) MinecraftRedux.LOGGER.warn("Explorer map {} could not find {}", id, request.destination, failure);
                finish(level, id, request, found == null ? null : found.getFirst());
            });
        }

        private void finish(ServerLevel level, int id, Request request, BlockPos target) {
            request.done = true;
            request.target = target;
            setDirty();
            var center = target == null ? request.origin : target;
            level.setMapData(new MapId(id), MapItemSavedData.createFresh(center.getX(), center.getZ(), request.zoom, true, true, request.dimension));
            if (target != null) {
                var stack = new ItemStack(Items.FILLED_MAP);
                stack.set(DataComponents.MAP_ID, new MapId(id));
                MapItem.renderBiomePreviewMap(level, stack);
            }
        }

        private static Store load(CompoundTag tag, HolderLookup.Provider registries) {
            var store = new Store();
            var entries = tag.getList("maps", 10);
            for (int index = 0; index < entries.size(); index++) {
                var entry = entries.getCompound(index);
                store.requests.put(entry.getInt("id"), Request.load(entry));
            }
            return store;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            var entries = new ListTag();
            requests.forEach((id, request) -> entries.add(request.save(id)));
            tag.put("maps", entries);
            return tag;
        }
    }

    private ExplorationMaps() {}
}
