package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.mixin.StructureLocateChunkAccess;
import com.haugen.redux.mixin.StructureLocateRingAccess;
import com.haugen.redux.worldgen.continent.ContinentalManorPlacement;
import com.haugen.redux.worldgen.continent.ContinentalOutpostPlacement;
import com.mojang.datafixers.util.Pair;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeoutException;
import net.minecraft.Util;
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
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/** Server-thread search bookkeeping; expensive structure starts use Minecraft's generation workers. */
public final class StructureLocateSearch {
    private static final TicketType<Long> TICKET = TicketType.create("redux_structure_locate", Long::compareTo);
    private static final int TICKET_LEVEL = ChunkLevel.byStatus(ChunkStatus.STRUCTURE_STARTS);
    private static final Map<MinecraftServer, ArrayDeque<Search>> SEARCHES = new IdentityHashMap<>();
    private static long nextTicket;

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(StructureLocateSearch::tick);
        ServerWorldEvents.UNLOAD.register((server, level) -> cancel(level));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            var searches = SEARCHES.remove(server);
            if (searches != null) searches.forEach(Search::cancel);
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
        SEARCHES.computeIfAbsent(level.getServer(), server -> new ArrayDeque<>()).addLast(search);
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
        long deadline = System.nanoTime() + 2_000_000;
        // Rotate even when the deadline leaves some searches unvisited.
        int turns = searches.size();
        while (turns-- > 0 && !searches.isEmpty() && System.nanoTime() - deadline < 0) {
            var search = searches.removeFirst();
            try {
                if (search.disconnected.getAsBoolean()) search.cancel();
                if (!search.result.isDone()) search.advance(deadline);
            } catch (Exception failure) {
                search.fail(failure);
            }
            if (!search.result.isDone()) searches.addLast(search);
        }
        if (searches.isEmpty()) SEARCHES.remove(server);
    }

    private record Group(StructurePlacement placement, Set<Holder<Structure>> structures) {}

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
        private RingCandidates ringCandidates;
        private SpreadCandidates spreadCandidates;
        private boolean foundOnRing;
        private record Pending(Group group, Iterator<Holder<Structure>> holders,
                               CompletableFuture<ChunkResult<ChunkAccess>> future, ChunkTicket lease) {}
        private Pending pending;
        private CompletableFuture<Optional<ChunkPos>> regionalCandidate;
        private record Match(Group group, ChunkPos chunk, Pair<BlockPos, Holder<Structure>> location) {}
        private Match best;
        private boolean claiming;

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
        public boolean isCancelled() { return result.isCancelled(); }

        public void cancel() {
            if (!level.getServer().isSameThread()) { level.getServer().execute(this::cancel); return; }
            if (result.isDone()) return;
            release();
            ringCandidates = null;
            result.cancel(false);
        }

        private void fail(Throwable failure) {
            release();
            ringCandidates = null;
            result.completeExceptionally(failure);
        }

        private void advance(long deadline) {
            if (System.nanoTime() - started > 120_000_000_000L) {
                fail(new TimeoutException("Structure search exceeded two minutes"));
                return;
            }
            for (int steps = 0; steps < 16 && System.nanoTime() - deadline < 0 && !result.isDone(); steps++) {
                if (pending != null) {
                    if (!pending.future().isDone()) return;
                    checkStart();
                } else if (!nextCandidate()) {
                    return;
                }
            }
        }

        private void checkStart() {
            var chunk = pending.future().getNow(null).orElseThrow(() -> new IllegalStateException("Structure search chunk unloaded"));
            if (claiming) {
                claim(chunk);
                return;
            }
            var holder = pending.holders().next();
            var start = chunk.getStartForStructure(holder.value());
            if (start == null || !start.isValid() || skipKnown && !start.canBeReferenced()) {
                if (!pending.holders().hasNext()) release();
                return;
            }
            var found = Pair.of(pending.group().placement.getLocatePos(start.getChunkPos()), holder);
            if (best == null || origin.distSqr(found.getFirst()) < origin.distSqr(best.location().getFirst())) {
                best = new Match(pending.group(), chunk.getPos(), found);
            }
            if (ringGroup < rings.size()) {
                ringGroup++;
                ringCandidates = null;
            } else {
                spreadGroup++;
                spreadCandidates = null;
                foundOnRing = true;
            }
            release();
        }

        private boolean nextCandidate() {
            var state = level.getChunkSource().getGeneratorState();
            if (ringGroup < rings.size()) {
                var group = rings.get(ringGroup);
                if (ringCandidates == null) {
                    var future = ((StructureLocateRingAccess) state).redux$ringPositions().get((ConcentricRingsStructurePlacement) group.placement);
                    if (future == null) throw new IllegalStateException("Missing structure ring positions");
                    if (!future.isDone()) return false;
                    ringCandidates = new RingCandidates(future.getNow(List.of()).iterator());
                }
                if (ringCandidates.collect(origin)) return true;
                ChunkPos candidate = ringCandidates.poll();
                if (candidate != null) request(group, candidate);
                else {
                    ringGroup++;
                    ringCandidates = null;
                }
                return true;
            }
            if (spread.isEmpty() || distance > radius || spreadGroup == spread.size() && foundOnRing) {
                if (skipKnown && best != null) {
                    // The winning chunk may have unloaded while we searched the other groups.
                    claiming = true;
                    request(best.group(), best.chunk());
                    return true;
                }
                result.complete(best == null ? null : best.location());
                return false;
            }
            if (spreadGroup == spread.size()) {
                spreadGroup = 0;
                distance++;
                return true;
            }
            var group = spread.get(spreadGroup);
            if (regionalCandidate != null) {
                if (!regionalCandidate.isDone()) return false;
                var position = regionalCandidate.join();
                regionalCandidate = null;
                position.ifPresent(pos -> request(group, pos));
                return true;
            }
            if (spreadCandidates == null) spreadCandidates = new SpreadCandidates(distance);
            if (spreadCandidates.exhausted()) {
                spreadCandidates = null;
                spreadGroup++;
                return true;
            }
            var placement = (RandomSpreadStructurePlacement) group.placement;
            if (placement instanceof ContinentalManorPlacement manor) {
                var query = spreadCandidates.nextQuery(manor.spacingX(), manor.spacingZ(), origin);
                regionalCandidate = CompletableFuture.supplyAsync(() -> manor.siteAt(query.x, query.z), Util.backgroundExecutor());
            } else {
                var query = spreadCandidates.nextQuery(placement.spacing(), placement.spacing(), origin);
                var candidate = placement.getPotentialStructureChunk(state.getLevelSeed(), query.x, query.z);
                if (placement instanceof ContinentalOutpostPlacement) {
                    regionalCandidate = CompletableFuture.supplyAsync(() -> placement.isStructureChunk(state, candidate.x, candidate.z)
                            ? Optional.of(candidate) : Optional.empty(), Util.backgroundExecutor());
                } else {
                    request(group, candidate);
                }
            }
            return true;
        }

        private void request(Group group, ChunkPos position) {
            var lease = new ChunkTicket(level, position, ticket);
            try {
                var access = (StructureLocateChunkAccess) level.getChunkSource();
                pending = new Pending(group, group.structures().iterator(),
                        access.redux$requestChunk(position.x, position.z, ChunkStatus.STRUCTURE_STARTS, true), lease);
            } catch (RuntimeException failure) {
                lease.close();
                throw failure;
            }
        }

        private void claim(ChunkAccess chunk) {
            // Recheck and consume the reference in one server-thread turn, with the ticket held.
            var start = chunk.getStartForStructure(best.location().getSecond().value());
            if (start != null && start.isValid() && start.canBeReferenced()) {
                level.structureManager().addReference(start);
                chunk.setUnsaved(true);
                release();
                result.complete(best.location());
                return;
            }
            // Another map won. Revisit all groups without extending the original deadline.
            release();
            best = null;
            claiming = foundOnRing = false;
            ringGroup = spreadGroup = distance = 0;
            ringCandidates = null;
            spreadCandidates = null;
        }

        private void release() {
            if (regionalCandidate != null) {
                regionalCandidate.cancel(false);
                regionalCandidate = null;
            }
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

    private record RingCandidate(ChunkPos position, double distance, int ordinal) {}

    private static final class RingCandidates {
        private final Iterator<ChunkPos> source;
        private final PriorityQueue<RingCandidate> ordered = new PriorityQueue<>(
                Comparator.comparingDouble(RingCandidate::distance).thenComparingInt(RingCandidate::ordinal));
        private int ordinal;

        RingCandidates(Iterator<ChunkPos> source) {
            this.source = source;
        }

        boolean collect(BlockPos origin) {
            for (int count = 0; count < 32 && source.hasNext(); count++) {
                var pos = source.next();
                double distance = origin.distToLowCornerSqr(pos.getMinBlockX() + 8, 32, pos.getMinBlockZ() + 8);
                // Equal distances keep the stable order of the original ring list.
                ordered.add(new RingCandidate(pos, distance, ordinal++));
            }
            return source.hasNext();
        }

        ChunkPos poll() {
            var candidate = ordered.poll();
            return candidate == null ? null : candidate.position();
        }
    }

    private static final class SpreadCandidates {
        private final int radius;
        private int x, z;

        SpreadCandidates(int radius) {
            this.radius = radius;
            x = z = -radius;
        }

        boolean exhausted() {
            return x > radius;
        }

        ChunkPos nextQuery(int spacingX, int spacingZ, BlockPos origin) {
            var position = new ChunkPos((origin.getX() >> 4) + spacingX * x, (origin.getZ() >> 4) + spacingZ * z);
            if (z == radius) {
                x++;
                z = -radius;
            } else {
                z = x == -radius || x == radius ? z + 1 : radius;
            }
            return position;
        }
    }

    private StructureLocateSearch() {}
}
