package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.mixin.StructureLocateChunkAccess;
import com.haugen.redux.mixin.StructureLocateRingAccess;
import com.mojang.datafixers.util.Pair;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeoutException;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ResourceOrTagKeyArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.commands.LocateCommand;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/** Server-thread search bookkeeping; expensive structure starts use Minecraft's generation workers. */
public final class StructureLocateSearch {
    private static final TicketType<Long> TICKET = TicketType.create("redux_structure_locate", Long::compareTo);
    private static final int TICKET_LEVEL = ChunkLevel.byStatus(ChunkStatus.STRUCTURE_STARTS);
    private static final Map<MinecraftServer, List<Search>> SEARCHES = new IdentityHashMap<>();
    private static long nextTicket;

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(StructureLocateSearch::tick);
        ServerWorldEvents.UNLOAD.register((server, level) -> cancel(level));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            var searches = SEARCHES.remove(server);
            if (searches != null) searches.forEach(search -> search.cancel());
        });
    }

    public static void locate(CommandSourceStack source, ResourceOrTagKeyArgument.Result<Structure> target, HolderSet<Structure> structures) {
        // A new request from the same sender replaces the old one instead of accumulating searches.
        var searches = SEARCHES.get(source.getServer());
        if (searches != null) for (var search : List.copyOf(searches)) {
            if (search.sender != null && search.sender.equals(sender(source))) search.cancel();
        }
        var origin = BlockPos.containing(source.getPosition());
        var search = start(source.getLevel(), structures, origin, 100);
        search.sender = sender(source);
        source.sendSuccess(() -> Component.translatable("commands.minecraft-redux.locate.searching", target.asPrintable()), false);
        search.result.whenComplete((found, failure) -> {
            if (search.result.isCancelled() || disconnected(source)) return;
            if (failure != null) {
                source.sendFailure(Component.translatable("commands.minecraft-redux.locate.stopped", target.asPrintable()));
                if (!(failure instanceof TimeoutException)) MinecraftRedux.LOGGER.error("Structure search failed", failure);
            } else if (found == null) {
                source.sendFailure(Component.translatable("commands.locate.structure.not_found", target.asPrintable()));
            } else {
                LocateCommand.showLocateResult(source, target, origin, found, "commands.locate.structure.success", false,
                        Duration.ofNanos(System.nanoTime() - search.started));
            }
        });
        search.disconnected = () -> disconnected(source);
    }

    private static Object sender(CommandSourceStack source) {
        return source.getEntity() == null ? source.getTextName() : source.getEntity().getUUID();
    }

    private static boolean disconnected(CommandSourceStack source) {
        return source.getEntity() instanceof ServerPlayer player && source.getServer().getPlayerList().getPlayer(player.getUUID()) != player;
    }

    public static Search start(ServerLevel level, HolderSet<Structure> structures, BlockPos origin, int radius) {
        return start(level, structures, origin, radius, false);
    }

    public static Search start(ServerLevel level, HolderSet<Structure> structures, BlockPos origin, int radius, boolean skipKnown) {
        if (!level.getServer().isSameThread()) throw new IllegalStateException("Structure searches must start on the server thread");
        var search = new Search(level, structures, origin, radius, skipKnown);
        SEARCHES.computeIfAbsent(level.getServer(), server -> new ArrayList<>()).add(search);
        return search;
    }

    public static void cancel(ServerLevel level) {
        var searches = SEARCHES.get(level.getServer());
        if (searches != null) for (var search : List.copyOf(searches)) {
            if (search.level == level) search.cancel();
        }
    }

    private static void tick(MinecraftServer server) {
        var searches = SEARCHES.get(server);
        if (searches == null) return;
        // Never wait on a future, including for concentric-ring biome searches.
        long deadline = System.nanoTime() + 2_000_000;
        for (var search : List.copyOf(searches)) {
            try {
                if (search.disconnected.getAsBoolean()) search.cancel();
                if (!search.result.isDone()) search.advance(deadline);
            } catch (Exception failure) {
                search.fail(failure);
            }
            if (search.result.isDone()) searches.remove(search);
        }
        if (searches.isEmpty()) SEARCHES.remove(server);
    }

    private record Group(StructurePlacement placement, Set<Holder<Structure>> structures) {}

    public enum Outcome { RUNNING, FOUND, EXHAUSTED, TIMED_OUT, CANCELLED, FAILED }

    public static final class Search {
        private final ServerLevel level;
        private final BlockPos origin;
        private final int radius;
        private final boolean skipKnown;
        private final long ticket = ++nextTicket;
        private final long started = System.nanoTime();
        private final List<Group> rings = new ArrayList<>();
        private final List<Group> spread = new ArrayList<>();
        private final CompletableFuture<Pair<BlockPos, Holder<Structure>>> result = new CompletableFuture<>();
        private java.util.function.BooleanSupplier disconnected = () -> false;
        private Object sender;
        private int ringGroup, spreadGroup, distance;
        private Iterator<ChunkPos> positions;
        private boolean foundOnRing;
        private record Pending(Group group, ChunkPos pos, CompletableFuture<ChunkResult<ChunkAccess>> future, ChunkTicket lease) {}
        private Pending pending;
        private volatile Outcome outcome = Outcome.RUNNING;
        private Pair<BlockPos, Holder<Structure>> best;
        private StructureStart bestStart;

        private Search(ServerLevel level, HolderSet<Structure> structures, BlockPos origin, int radius, boolean skipKnown) {
            this.level = level;
            this.origin = origin.immutable();
            this.radius = radius;
            this.skipKnown = skipKnown;
            var state = level.getChunkSource().getGeneratorState();
            var grouped = new LinkedHashMap<StructurePlacement, Set<Holder<Structure>>>();
            for (var structure : structures) for (var placement : state.getPlacementsForStructure(structure)) {
                grouped.computeIfAbsent(placement, key -> new LinkedHashSet<>()).add(structure);
            }
            grouped.forEach((placement, holders) -> {
                var group = new Group(placement, holders);
                if (placement instanceof ConcentricRingsStructurePlacement) rings.add(group);
                else if (placement instanceof RandomSpreadStructurePlacement) spread.add(group);
            });
        }

        public CompletionStage<Pair<BlockPos, Holder<Structure>>> result() { return result.minimalCompletionStage(); }
        public Outcome outcome() { return outcome; }
        public boolean isCancelled() { return outcome == Outcome.CANCELLED; }

        public void cancel() {
            if (!level.getServer().isSameThread()) { level.getServer().execute(this::cancel); return; }
            if (result.isDone()) return;
            release();
            outcome = Outcome.CANCELLED;
            result.cancel(false);
        }

        private void fail(Throwable failure) {
            release();
            outcome = failure instanceof TimeoutException ? Outcome.TIMED_OUT : Outcome.FAILED;
            result.completeExceptionally(failure);
        }

        private void advance(long deadline) {
            if (System.nanoTime() - started > 120_000_000_000L) {
                fail(new TimeoutException("Structure search exceeded two minutes"));
                return;
            }
            for (int steps = 0; steps < 16 && System.nanoTime() < deadline && !result.isDone(); steps++) {
                if (pending != null) {
                    if (!pending.future().isDone()) return;
                    var chunk = pending.future().getNow(null).orElseThrow(() -> new IllegalStateException("Structure search chunk unloaded"));
                    for (var holder : pending.group().structures) {
                        var start = chunk.getStartForStructure(holder.value());
                        if (start == null || !start.isValid() || skipKnown && !start.canBeReferenced()) continue;
                        var found = Pair.of(pending.group().placement.getLocatePos(start.getChunkPos()), holder);
                        if (best == null || origin.distSqr(found.getFirst()) < origin.distSqr(best.getFirst())) {
                            best = found;
                            bestStart = start;
                        }
                        if (ringGroup < rings.size()) ringGroup++;
                        else { spreadGroup++; foundOnRing = true; }
                        positions = null;
                        break;
                    }
                    release();
                }
                var group = nextGroup();
                if (group == null) return;
                var position = positions.next();
                var lease = new ChunkTicket(level, position, ticket);
                try {
                    var access = (StructureLocateChunkAccess) level.getChunkSource();
                    pending = new Pending(group, position, access.redux$requestChunk(position.x, position.z, ChunkStatus.STRUCTURE_STARTS, true), lease);
                } catch (RuntimeException failure) { lease.close(); throw failure; }
            }
        }

        private Group nextGroup() {
            var state = level.getChunkSource().getGeneratorState();
            while (ringGroup < rings.size()) {
                var group = rings.get(ringGroup);
                if (positions == null) {
                    var future = ((StructureLocateRingAccess) state).redux$ringPositions().get((ConcentricRingsStructurePlacement) group.placement);
                    if (future == null) throw new IllegalStateException("Missing structure ring positions");
                    if (!future.isDone()) return null;
                    positions = future.getNow(List.of()).stream().sorted(Comparator.comparingDouble(pos -> origin.distSqr(
                            new BlockPos(pos.getMinBlockX() + 8, 32, pos.getMinBlockZ() + 8)))).iterator();
                }
                if (positions.hasNext()) return group;
                ringGroup++;
                positions = null;
            }
            while (!spread.isEmpty() && distance <= radius) {
                if (spreadGroup == spread.size()) {
                    if (foundOnRing) { complete(); return null; }
                    spreadGroup = 0;
                    distance++;
                    if (distance > radius) break;
                }
                var group = spread.get(spreadGroup);
                if (positions == null) {
                    var placement = (RandomSpreadStructurePlacement) group.placement;
                    int r = distance;
                    positions = IntStream.rangeClosed(-r, r).boxed().flatMap(x ->
                            (x == -r || x == r ? IntStream.rangeClosed(-r, r) : IntStream.of(-r, r)).mapToObj(z ->
                                    placement.getPotentialStructureChunk(state.getLevelSeed(), (origin.getX() >> 4) + placement.spacing() * x,
                                            (origin.getZ() >> 4) + placement.spacing() * z))).iterator();
                }
                if (positions.hasNext()) return group;
                spreadGroup++;
                positions = null;
            }
            complete();
            return null;
        }

        private void complete() {
            if (skipKnown && bestStart != null) level.structureManager().addReference(bestStart);
            release();
            outcome = best == null ? Outcome.EXHAUSTED : Outcome.FOUND;
            result.complete(best);
        }

        private void release() {
            if (pending != null) pending.lease().close();
            pending = null;
        }

        private static final class ChunkTicket implements AutoCloseable {
            private final ServerLevel level;
            private final ChunkPos position;
            private final long ticket;
            private boolean open = true;
            ChunkTicket(ServerLevel level, ChunkPos position, long ticket) {
                this.level = level; this.position = position; this.ticket = ticket;
                ((StructureLocateChunkAccess) level.getChunkSource()).redux$distanceManager().addTicket(TICKET, position, TICKET_LEVEL, ticket);
            }
            @Override public void close() {
                if (!open) return;
                open = false;
                ((StructureLocateChunkAccess) level.getChunkSource()).redux$distanceManager().removeTicket(TICKET, position, TICKET_LEVEL, ticket);
            }
        }
    }

    private StructureLocateSearch() {}
}
