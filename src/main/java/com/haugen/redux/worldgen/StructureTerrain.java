package com.haugen.redux.worldgen;

import com.mojang.datafixers.util.Either;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Reject unsuitable starts before they are saved, referenced by locate, or placed in any chunk. */
public final class StructureTerrain {
    public enum Site { LAND, VILLAGE, WETLAND, ISLAND, SEABED, NETHER_GROUND, CAVE, SPAN, FLOATING, BURIED }

    /** First-free floor heights; a small foundation allowance is deliberate, cliffs are not. */
    public static boolean flatEnough(int minimum, int maximum, int entrance, int tolerance) {
        return maximum - minimum <= tolerance && minimum >= entrance - tolerance && maximum <= entrance + tolerance;
    }

    public static Site site(ResourceLocation id, Structure structure) {
        String name = id == null ? "" : id.getPath();
        if (id != null && (id.getNamespace().equals("minecraft") || id.getNamespace().equals("minecraft-redux"))
                && name.startsWith("village_")) return Site.VILLAGE;
        if (name.equals("end_castle") || name.equals("end_ship")) return Site.FLOATING;
        if (name.equals("end_lighthouse") || structure.type() == StructureType.END_CITY) return Site.ISLAND;
        if (name.equals("hamlet") || name.equals("piglin_camp")) return Site.NETHER_GROUND;
        if (name.equals("piglin_donjon") || name.equals("citadel") || name.equals("fortress") || name.equals("ruined_portal_nether")) return Site.SPAN;
        if (name.startsWith("underground/")) return Site.CAVE;
        if (name.equals("witch_hut") || structure.type() == StructureType.SWAMP_HUT) return Site.WETLAND;
        if (structure instanceof net.minecraft.world.level.levelgen.structure.structures.ShipwreckStructure wreck && wreck.isBeached) return Site.LAND;
        if (structure.type() == StructureType.OCEAN_RUIN || structure.type() == StructureType.OCEAN_MONUMENT
                || structure.type() == StructureType.SHIPWRECK || name.equals("ruined_portal_ocean")) return Site.SEABED;
        if (structure.type() == StructureType.STRONGHOLD || structure.type() == StructureType.MINESHAFT
                || structure.type() == StructureType.BURIED_TREASURE || structure.type() == StructureType.NETHER_FOSSIL
                || name.equals("ancient_city") || name.equals("fossil") || name.equals("trail_ruins") || name.equals("trial_chambers")) return Site.BURIED;
        return Site.LAND;
    }

    public static Optional<Structure.GenerationStub> validate(Structure structure, Structure.GenerationContext context,
                                                              Optional<Structure.GenerationStub> candidate) {
        if (candidate.isEmpty()) return candidate;
        var stub = candidate.get();
        var id = context.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(structure);
        var site = site(id, structure);
        var terrain = new Terrain(context);
        // Underground ruined portals deliberately carve into rock, like strongholds.
        if (structure.type() == StructureType.RUINED_PORTAL && site == Site.LAND
                && terrain.column(stub.position().getX(), stub.position().getZ()).floor - stub.position().getY() > 12) site = Site.BURIED;
        int entrance = stub.position().getY();
        if ((site == Site.LAND || site == Site.VILLAGE || site == Site.WETLAND || site == Site.ISLAND || site == Site.SEABED)
                && !coreFits(terrain, stub.position(), site)) return Optional.empty();

        // Generation stubs can be lazy and consume the layout RNG. Materialize exactly once.
        var builder = stub.getPiecesBuilder();
        var pieces = builder.build().pieces();
        if (pieces.isEmpty()) return Optional.empty();
        var bounds = builder.getBoundingBox();
        var samples = footprint(pieces, bounds, entrance, site);
        if (samples.isEmpty()) return Optional.empty();

        var shifts = new ArrayList<Integer>();
        if (site == Site.NETHER_GROUND || site == Site.CAVE) {
            var center = terrain.column(stub.position().getX(), stub.position().getZ());
            for (int dy = -24; dy <= 24; dy++) if (center.isFloor(entrance + dy)) shifts.add(dy);
            shifts.sort(Comparator.comparingInt(Math::abs));
        } else if (site == Site.SPAN) {
            shifts.add(0);
            for (int dy = 4; dy <= 24; dy += 4) { shifts.add(dy); shifts.add(-dy); }
        } else if (site == Site.SEABED && (structure.type() == StructureType.OCEAN_RUIN || structure.type() == StructureType.SHIPWRECK)) {
            // Vanilla ocean templates start at Y=90 and are lowered later during placement.
            shifts.add(terrain.column(stub.position().getX(), stub.position().getZ()).floor - bounds.minY());
        } else if (structure instanceof net.minecraft.world.level.levelgen.structure.structures.ShipwreckStructure wreck && wreck.isBeached) {
            // Beach wrecks deliberately sink half their hull into otherwise suitable sand.
            shifts.add(entrance - bounds.minY() - bounds.getYSpan() / 2 - 1);
        } else if (site == Site.ISLAND && id != null && id.getPath().equals("end_lighthouse")) {
            shifts.add(terrain.column(stub.position().getX(), stub.position().getZ()).floor - entrance);
        } else if (structure.type() == StructureType.SWAMP_HUT || structure.type() == StructureType.JUNGLE_TEMPLE
                || structure.type() == StructureType.DESERT_PYRAMID) {
            shifts.add(entrance - bounds.minY());
        } else shifts.add(0);

        boolean deferredVanillaGrounding = structure.type() == StructureType.OCEAN_RUIN || structure.type() == StructureType.SHIPWRECK
                || structure.type() == StructureType.SWAMP_HUT || structure.type() == StructureType.JUNGLE_TEMPLE
                || structure.type() == StructureType.DESERT_PYRAMID;
        for (int shift : shifts) {
            if (bounds.minY() + shift < context.heightAccessor().getMinBuildHeight() + 2
                    || bounds.maxY() + shift >= terrain.top - 2) continue;
            int floor = site == Site.SEABED ? terrain.column(stub.position().getX(), stub.position().getZ()).floor
                    : deferredVanillaGrounding ? entrance : entrance + shift;
            if (!fits(terrain, samples, site, floor, shift)) continue;
            var position = deferredVanillaGrounding ? stub.position() : stub.position().above(shift);
            if (!context.validBiome().test(context.biomeSource().getNoiseBiome(position.getX() >> 2, position.getY() >> 2,
                    position.getZ() >> 2, context.randomState().sampler()))) continue;
            if (shift != 0) for (var piece : pieces) {
                piece.move(0, shift, 0);
                if (piece instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece pool) {
                    pool.getJunctions().replaceAll(junction -> new net.minecraft.world.level.levelgen.structure.pools.JigsawJunction(
                            junction.getSourceX(), junction.getSourceGroundY() + shift, junction.getSourceZ(),
                            junction.getDeltaY(), junction.getDestProjection()));
                }
            }
            return Optional.of(new Structure.GenerationStub(position, Either.right(builder)));
        }
        return Optional.empty();
    }

    private static boolean coreFits(Terrain terrain, BlockPos origin, Site site) {
        int floor = terrain.column(origin.getX(), origin.getZ()).floor;
        if (site == Site.WETLAND) floor = terrain.column(origin.getX(), origin.getZ()).surface;
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int x = -8; x <= 8; x += 8) for (int z = -8; z <= 8; z += 8) {
            var column = terrain.column(origin.getX() + x, origin.getZ() + z);
            if (!waterFits(column, site)) return false;
            int height = site == Site.WETLAND ? column.surface : column.floor;
            min = Math.min(min, height); max = Math.max(max, height);
        }
        return flatEnough(min, max, floor, site == Site.VILLAGE ? 8 : 4);
    }

    private static boolean waterFits(Column column, Site site) {
        int depth = column.surface - column.floor;
        return switch (site) {
            case LAND, VILLAGE, ISLAND -> depth == 0;
            case WETLAND -> depth <= 4;
            case SEABED -> depth >= 3 && column.state(column.floor).getFluidState().is(net.minecraft.tags.FluidTags.WATER);
            default -> true;
        };
    }

    private static boolean fits(Terrain terrain, List<Sample> samples, Site site, int entrance, int shift) {
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (var sample : samples) {
            var column = terrain.column(sample.x, sample.z);
            if (sample.supported && (site == Site.LAND || site == Site.VILLAGE || site == Site.WETLAND || site == Site.ISLAND || site == Site.SEABED)) {
                if (!waterFits(column, site)) return false;
                int floor = site == Site.WETLAND ? column.surface : column.floor;
                min = Math.min(min, floor); max = Math.max(max, floor);
                int tolerance = site == Site.VILLAGE ? 12 : site == Site.SEABED ? 5 : 4;
                if (!flatEnough(min, max, entrance, tolerance)) return false;
            } else if (site == Site.NETHER_GROUND || site == Site.CAVE) {
                int floor = column.nearbyFloor(entrance, 4);
                if (floor == Integer.MIN_VALUE) return false;
                min = Math.min(min, floor); max = Math.max(max, floor);
                if (!flatEnough(min, max, entrance, 4)) return false;
            }

            // Village streets use gravity processors to follow each surface column. Their assembly
            // boxes reserve connecting space, rather than a fixed-height building interior.
            if (sample.terrainMatching) continue;

            if (site == Site.BURIED) {
                // Rock-carving is intentional; flooding the occupied depth is not.
                if (!column.state(sample.minY + shift + 1).getFluidState().isEmpty()
                        || !column.state((sample.minY + sample.maxY) / 2 + shift).getFluidState().isEmpty()) return false;
                continue;
            }
            int bottom = switch (site) {
                case SPAN -> sample.minY + shift + 2;
                case FLOATING -> sample.minY + shift - 2;
                default -> Math.max(sample.minY + shift + 2, entrance + 3);
            };
            int top = sample.maxY + shift + 2;
            for (int y = bottom; y <= top; y += 2) {
                var state = column.state(y);
                if (site == Site.SEABED) {
                    if (!state.isAir() && !state.getFluidState().is(net.minecraft.tags.FluidTags.WATER)) return false;
                } else if (!state.isAir()) return false;
            }
        }
        return true;
    }

    private record Sample(int x, int z, int minY, int maxY, boolean supported, boolean terrainMatching) {}

    private static List<Sample> footprint(List<StructurePiece> pieces, BoundingBox bounds, int entrance, Site site) {
        // At most a 14x14 grid of columns, independent of the number of jigsaw decorations/supports.
        int divisions = site == Site.BURIED ? 2 : 12;
        int cell = Math.max(4, (Math.max(bounds.getXSpan(), bounds.getZSpan()) + divisions - 1) / divisions);
        var samples = new LinkedHashMap<Long, Sample>();
        for (var piece : pieces) {
            var raw = piece.getBoundingBox();
            var box = new BoundingBox(raw.minX()-2,raw.minY(),raw.minZ()-2,raw.maxX()+2,raw.maxY(),raw.maxZ()+2);
            if (raw.getXSpan() < 4 && raw.getZSpan() < 4) continue;
            if (piece instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece pool
                    && pool.getElement() instanceof net.minecraft.world.level.levelgen.structure.pools.FeaturePoolElement) continue;
            // Upper End City branches/ships need clearance, but may hang over the void.
            boolean supported = site != Site.ISLAND || box.minY() <= entrance + 6;
            boolean terrainMatching = site == Site.VILLAGE
                    && piece instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece pool
                    && pool.getElement().getProjection() == net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool.Projection.TERRAIN_MATCHING;
            for (int cx = Math.floorDiv(box.minX(), cell); cx <= Math.floorDiv(box.maxX(), cell); cx++) {
                for (int cz = Math.floorDiv(box.minZ(), cell); cz <= Math.floorDiv(box.maxZ(), cell); cz++) {
                    int x = Math.max(box.minX(), Math.min(box.maxX(), cx * cell + cell / 2));
                    int z = Math.max(box.minZ(), Math.min(box.maxZ(), cz * cell + cell / 2));
                    long key = BlockPos.asLong(cx, 0, cz);
                    var old = samples.get(key);
                    // A road must never dilute the clearance checks for a building in the same cell.
                    if (old == null || old.terrainMatching && !terrainMatching) {
                        samples.put(key, new Sample(x, z, box.minY(), box.maxY(), supported, terrainMatching));
                    } else if (old.terrainMatching == terrainMatching) {
                        samples.put(key, new Sample(old.x, old.z, Math.min(old.minY, box.minY()), Math.max(old.maxY, box.maxY()),
                                old.supported || supported, terrainMatching));
                    }
                }
            }
        }
        if (samples.isEmpty()) samples.put(0L, new Sample(bounds.getCenter().getX(), bounds.getCenter().getZ(), bounds.minY(), bounds.maxY(), true, false));
        return List.copyOf(samples.values());
    }

    private static final class Terrain {
        private final Structure.GenerationContext context;
        private final Long2ObjectOpenHashMap<Column> columns = new Long2ObjectOpenHashMap<>();
        private final int top;
        Terrain(Structure.GenerationContext context) {
            this.context = context;
            top = Math.min(context.heightAccessor().getMaxBuildHeight(), context.chunkGenerator().getMinY() + context.chunkGenerator().getGenDepth());
        }
        Column column(int x, int z) {
            long key = BlockPos.asLong(x, 0, z);
            Column column = columns.get(key);
            if (column == null) {
                column = new Column(context.chunkGenerator().getBaseColumn(x, z,
                        context.heightAccessor(), context.randomState()), context.heightAccessor().getMinBuildHeight(), top);
                columns.put(key, column);
            }
            return column;
        }
    }

    private static final class Column {
        private final NoiseColumn blocks;
        private final int floor;
        private final int surface;
        Column(NoiseColumn blocks, int bottom, int top) {
            this.blocks = blocks;
            int surface = bottom, floor = bottom;
            for (int y = top - 1; y >= bottom; y--) {
                var state = blocks.getBlock(y);
                if (!state.isAir() && surface == bottom) surface = y + 1;
                if (state.blocksMotion() && state.getFluidState().isEmpty()) { floor = y + 1; break; }
            }
            this.floor = floor; this.surface = surface;
        }
        BlockState state(int y) { return blocks.getBlock(y); }
        boolean isFloor(int y) {
            return state(y).isAir() && state(y - 1).blocksMotion() && state(y - 1).getFluidState().isEmpty() && !state(y - 1).is(Blocks.BEDROCK);
        }
        int nearbyFloor(int y, int distance) {
            if (isFloor(y)) return y;
            for (int d = 1; d <= distance; d++) {
                if (isFloor(y + d)) return y + d;
                if (isFloor(y - d)) return y - d;
            }
            return Integer.MIN_VALUE;
        }
    }

    private StructureTerrain() {}
}
