package com.haugen.redux.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;

/** Complete chunk-local landforms before any neighboring chunk can place vegetation here. */
public final class LandscapeTerrain {
    private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);
    public static boolean active() { return ACTIVE.get(); }

    public static void sealWaterline(WorldGenRegion world, ChunkAccess chunk) {
        if (!(chunk instanceof ProtoChunk proto)) return;
        var carves = proto.getCarvingMask(GenerationStep.Carving.AIR);
        if (carves == null) return;
        int waterline = world.getSeaLevel() - 1;
        if (waterline - 4 < chunk.getMinBuildHeight() || waterline + 1 >= chunk.getMaxBuildHeight()) return;
        var origin = chunk.getPos().getWorldPosition();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            var surface = origin.offset(x, waterline, z);
            // Work after adjacent chunks finish carving and before any ponds or plants are placed.
            // Repair only carved air touching a surface-water column, leaving deeper cave mouths open.
            boolean waterAbove = source(world, surface) || source(world, surface.above());
            for (int y = waterline - 3; y <= waterline + 1; y++) {
                if (!carves.get(x, y, z)) continue;
                var pos = surface.atY(y);
                if (!chunk.getBlockState(pos).isAir()) continue;
                boolean leaks = waterAbove && source(world, pos.above());
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    if (leaks) break;
                    leaks = source(world, pos.relative(side))
                            && (y >= waterline || source(world, surface.relative(side)));
                }
                if (!leaks) continue;
                var biome = world.getBiome(pos);
                var bank = biome.is(net.minecraft.tags.BiomeTags.IS_BADLANDS) ? Blocks.TERRACOTTA
                        : biome.is(net.minecraft.world.level.biome.Biomes.DESERT)
                            || biome.is(com.haugen.redux.MinecraftRedux.id("desert_oasis"))
                            || biome.is(com.haugen.redux.MinecraftRedux.id("sandstone_valley")) ? Blocks.SANDSTONE
                        : biome.is(com.haugen.redux.MinecraftRedux.id("bamboo_wetlands"))
                            || biome.is(com.haugen.redux.registry.ReduxBiomes.MARSHLANDS) ? Blocks.MUD : Blocks.STONE;
                chunk.setBlockState(pos, bank.defaultBlockState(), false);
            }
        }
    }

    private static boolean source(WorldGenRegion world, BlockPos pos) {
        var fluid = world.getFluidState(pos);
        return fluid.isSource() && fluid.is(FluidTags.WATER);
    }

    public static void build(WorldGenRegion world, StructureManager structures, NoiseBasedChunkGenerator generator, ChunkAccess chunk) {
        try (var biomes = LandscapeBiomes.begin(world, generator);
             var clearance = StructureClearance.begin(world, chunk.getPos(), structures)) {
            var query = LandscapeBiomes.surfaceQuery(world, generator);
            var selected = new java.util.LinkedHashSet<Holder<Biome>>();
            var origin = chunk.getPos().getWorldPosition();
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) selected.add(query.apply(origin.offset(x, 0, z)));
            boolean needed = selected.stream().flatMap(biome -> biome.value().getGenerationSettings().features().stream())
                    .flatMap(net.minecraft.core.HolderSet::stream).anyMatch(placed -> terrain(placed.value().feature().value().config()));
            if (!needed) return;
            // Preserve the same cross-biome feature order as decoration, including channels before soil.
            var steps = FeatureSorter.buildFeaturesPerStep(java.util.List.copyOf(selected),
                    biome -> generator.getBiomeGenerationSettings(biome).features(), true);
            ACTIVE.set(true);
            try {
                for (var step : steps) for (var placed : step.features()) {
                    var feature = placed.feature().value();
                    if (!terrain(feature.config())) continue;
                    feature.place(world, generator, RandomSource.create(world.getSeed() ^ chunk.getPos().toLong()), origin);
                }
                Heightmap.primeHeightmaps(chunk, java.util.Set.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG,
                        Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.WORLD_SURFACE, Heightmap.Types.MOTION_BLOCKING,
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES));
            } finally { ACTIVE.remove(); }
        }
    }

    private static boolean terrain(Object config) {
        return config instanceof LandscapeFeature.Config landscape && landscape.component().stage == LandscapeFeature.Stage.TERRAIN;
    }
    private LandscapeTerrain() {}
}
