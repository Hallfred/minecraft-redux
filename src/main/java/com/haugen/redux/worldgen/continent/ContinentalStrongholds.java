package com.haugen.redux.worldgen.continent;

import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

/**
 * Runtime replacement of vanilla's finite rings, scoped to continental generators.
 * Extending random spread preserves vanilla locate, exploration maps and Eyes of Ender.
 * The rectangular cell's unique candidate is independent of which chunk asks for it.
 */
public final class ContinentalStrongholds extends RandomSpreadStructurePlacement {
    private final ContinentalModel model;
    private final BiomeSource source;
    private final Climate.Sampler sampler;
    private final Structure structure;
    private final java.util.concurrent.ConcurrentMap<Long, ChunkPos> candidates = new java.util.concurrent.ConcurrentHashMap<>();

    public ContinentalStrongholds(ContinentalModel model, BiomeSource source, Climate.Sampler sampler, Structure structure) {
        super(Math.min(model.settings().spacingX(), model.settings().spacingZ()) / 16, 0, RandomSpreadType.LINEAR, 0);
        this.model = model; this.source = source; this.sampler = sampler; this.structure = structure;
    }

    public static java.util.List<Holder<StructureSet>> replace(java.util.List<Holder<StructureSet>> sets,
            ContinentalModel model, BiomeSource source, Climate.Sampler sampler) {
        return sets.stream().map(holder -> {
            var set = holder.value();
            // Do not reinterpret arbitrary third-party sets that mix strongholds with other structures.
            if (set.structures().size() != 1 || set.structures().getFirst().structure().value().type() != StructureType.STRONGHOLD)
                return holder;
            return Holder.direct(new StructureSet(set.structures(),
                    new ContinentalStrongholds(model, source, sampler, set.structures().getFirst().structure().value())));
        }).toList();
    }

    @Override public ChunkPos getPotentialStructureChunk(long seed, int chunkX, int chunkZ) {
        int cellX = model.cellX(chunkX * 16.0 + 8), cellZ = model.cellZ(chunkZ * 16.0 + 8);
        long key = (long) cellX << 32 ^ (cellZ & 0xffffffffL);
        ChunkPos cached = candidates.get(key);
        if (cached != null) return cached;
        ChunkPos candidate = find(cellX, cellZ);
        // Bounded shared cache; no retained chunk or world references and no eviction-dependent decisions.
        if (candidates.size() < 1024) candidates.putIfAbsent(key, candidate);
        return candidate;
    }

    private ChunkPos find(int cellX, int cellZ) {
        var continent = model.continent(cellX, cellZ);
        for (double latitude : new double[]{-0.55, -0.4, -0.7, -0.25}) {
            for (int offset : new int[]{0, -1, 1, -2, 2, -3, 3, -4, 4}) {
                int x = (int) (continent.centerX() + offset * continent.radiusX() * 0.12);
                int z = (int) (continent.centerZ() + latitude * continent.radiusZ());
                var pos = new ChunkPos(x >> 4, z >> 4);
                var sample = model.sample(pos.getMiddleBlockX(), pos.getMiddleBlockZ());
                if (sample.mainlandDistance() > 600 && sample.continentalness() > 0.05 && sample.temperature() < -0.25
                        && structure.biomes().contains(source.getNoiseBiome(pos.x * 4, 0, pos.z * 4, sampler))) return pos;
            }
        }
        // Custom datapacks can remove every valid northern biome. Retain a deterministic mainland fallback.
        return new ChunkPos((int) continent.centerX() >> 4, (int) (continent.centerZ() - continent.radiusZ() * 0.4) >> 4);
    }
}
