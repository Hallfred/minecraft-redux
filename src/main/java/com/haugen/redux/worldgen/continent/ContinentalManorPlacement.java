package com.haugen.redux.worldgen.continent;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.haugen.redux.MinecraftRedux;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** Picks one validated woodland site from a bounded, seed-stable search on each continent. */
public final class ContinentalManorPlacement extends RandomSpreadStructurePlacement {
    private static final ResourceKey<Structure> MANOR = ResourceKey.create(Registries.STRUCTURE, MinecraftRedux.id("illager_manor"));
    private static final ResourceKey<StructureSet> VILLAGES = ResourceKey.create(Registries.STRUCTURE_SET,
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("villages"));
    public static final int VILLAGE_SEPARATION_CHUNKS = 16;
    private static final int SAMPLE_COUNT = 384;
    private static final int LAYOUT_ATTEMPTS = 12;

    private final ContinentalModel model;
    private final ChunkGeneratorStructureState state;
    private final ChunkGenerator generator;
    private final RegistryAccess registries;
    private final StructureTemplateManager templates;
    private final LevelHeightAccessor heights;
    private final Structure manor;
    private final LoadingCache<ChunkPos, Optional<ChunkPos>> sites = CacheBuilder.newBuilder().maximumSize(256)
            .build(CacheLoader.from(this::findSite));

    private ContinentalManorPlacement(ContinentalModel model, ChunkGeneratorStructureState state,
                                      ChunkGenerator generator, RegistryAccess registries,
                                      StructureTemplateManager templates, LevelHeightAccessor heights, Structure manor) {
        super(Math.min(model.settings().spacingX(), model.settings().spacingZ()) / 16, 0, RandomSpreadType.LINEAR, 10387319);
        this.model = model;
        this.state = state;
        this.generator = generator;
        this.registries = registries;
        this.templates = templates;
        this.heights = heights;
        this.manor = manor;
    }

    public static List<Holder<StructureSet>> replace(List<Holder<StructureSet>> sets,
                                                    ChunkGeneratorStructureState state, ChunkGenerator generator,
                                                    RegistryAccess registries, StructureTemplateManager templates,
                                                    LevelHeightAccessor heights) {
        var model = ContinentalDensity.model(state.randomState());
        if (model == null || !(generator.getBiomeSource() instanceof MultiNoiseBiomeSource)) return sets;
        return sets.stream().map(holder -> {
            var set = holder.value();
            if (set.structures().size() != 1 || !set.structures().getFirst().structure().is(MANOR)
                    || !(set.placement() instanceof RandomSpreadStructurePlacement)) return holder;

            return Holder.direct(new StructureSet(set.structures(), new ContinentalManorPlacement(model, state,
                    generator, registries, templates, heights, set.structures().getFirst().structure().value())));
        }).toList();
    }

    public Optional<ChunkPos> siteAt(int chunkX, int chunkZ) {
        return sites.getUnchecked(new ChunkPos(model.cellX(chunkX * 16.0 + 8), model.cellZ(chunkZ * 16.0 + 8)));
    }

    public int spacingX() { return model.settings().spacingX() / 16; }
    public int spacingZ() { return model.settings().spacingZ() / 16; }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int chunkX, int chunkZ) {
        // Vanilla's spread search expects a position. Only isPlacementChunk can accept it as a start.
        return siteAt(chunkX, chunkZ).orElseGet(() -> new ChunkPos(chunkX, chunkZ));
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        return siteAt(chunkX, chunkZ).filter(pos -> pos.x == chunkX && pos.z == chunkZ).isPresent();
    }

    private Optional<ChunkPos> findSite(ChunkPos cell) {
        var continent = model.continent(cell.x, cell.z);
        var random = RandomSource.create(continent.identity() ^ 10387319L);
        var biomeSource = (MultiNoiseBiomeSource) generator.getBiomeSource();
        var surface = ContinentalClimate.seed(state.randomState().sampler()).surface(biomeSource);
        var villages = registries.lookupOrThrow(Registries.STRUCTURE_SET).get(VILLAGES);
        var candidates = new ArrayList<Site>();
        for (int i = 0; i < SAMPLE_COUNT; i++) {
            int x = (int) (continent.centerX() + (random.nextDouble() * 2.0 - 1.0) * continent.radiusX() * 0.8);
            int z = (int) (continent.centerZ() + (random.nextDouble() * 2.0 - 1.0) * continent.radiusZ() * 0.7);
            var pos = new ChunkPos(x >> 4, z >> 4);
            var sample = model.sample(pos.getMiddleBlockX(), pos.getMiddleBlockZ());
            if (model.cellX(pos.getMiddleBlockX()) != cell.x || model.cellZ(pos.getMiddleBlockZ()) != cell.z
                    || !sample.continent().equals(continent) || !ContinentalStructures.isManorRegion(sample)
                    || sample.riverDistance() < 72 || sample.mountains() > 0.30) {
                continue;
            }
            var biome = surface.surfaceBiome(pos.getMiddleBlockX() >> 2, pos.getMiddleBlockZ() >> 2);
            if (!manor.biomes().contains(biome)
                    || villages.filter(set -> state.hasStructureChunkInRange(set, pos.x, pos.z, VILLAGE_SEPARATION_CHUNKS)).isPresent()) {
                continue;
            }
            var biomeId = biome.unwrapKey().map(ResourceKey::location).orElse(null);
            double fallbackPenalty = prefersDarkWoodland(biomeId) ? 0 : 1;
            candidates.add(new Site(pos, fallbackPenalty + sample.mountains() - sample.erosion() * 0.25 - sample.humidity() * 0.10));
        }
        candidates.sort(Comparator.comparingDouble(Site::score));
        return candidates.stream().map(Site::position).distinct().filter(this::hasDryApproach)
                .limit(LAYOUT_ATTEMPTS).filter(this::canGenerate).findFirst();
    }

    private static boolean prefersDarkWoodland(ResourceLocation biome) {
        return ResourceLocation.withDefaultNamespace("dark_forest").equals(biome)
                || MinecraftRedux.id("dark_taiga").equals(biome) || MinecraftRedux.id("dark_swamp").equals(biome);
    }

    private boolean hasDryApproach(ChunkPos pos) {
        int x = pos.getMinBlockX();
        int z = pos.getMinBlockZ();
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (int dx : new int[]{-12, 0, 12}) {
            for (int dz : new int[]{-12, 0, 12}) {
                int y = generator.getBaseHeight(x + dx, z + dz, Heightmap.Types.WORLD_SURFACE_WG, heights, state.randomState());
                if (y <= generator.getSeaLevel() + 2) return false;
                min = Math.min(min, y);
                max = Math.max(max, y);
            }
        }
        return max - min <= 8;
    }

    private boolean canGenerate(ChunkPos pos) {
        var context = new Structure.GenerationContext(registries, generator, generator.getBiomeSource(),
                state.randomState(), templates, state.getLevelSeed(), pos, heights, manor.biomes()::contains);
        return manor.findValidGenerationPoint(context)
                .filter(stub -> stub.getPiecesBuilder().build().pieces().size() >= 4).isPresent();
    }

    private record Site(ChunkPos position, double score) {}
}
