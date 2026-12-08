package com.haugen.redux.worldgen.continent;

import com.haugen.redux.MinecraftRedux;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** Keeps the authored spread grid and village exclusion inside an irregular regional band. */
public final class ContinentalOutpostPlacement extends RandomSpreadStructurePlacement {
    private static final ResourceKey<StructureSet> OUTPOSTS = ResourceKey.create(Registries.STRUCTURE_SET,
            MinecraftRedux.id("pillager_outposts"));
    private static final double MID_RADIUS = 1_250;
    private static final double HALF_WIDTH = 280;

    private final RandomSpreadStructurePlacement spread;
    private final ContinentalManorPlacement manors;
    private final ContinentalModel model;

    private ContinentalOutpostPlacement(RandomSpreadStructurePlacement spread,
                                        ContinentalManorPlacement manors, ContinentalModel model) {
        super(spread.spacing(), spread.separation(), spread.spreadType(), 0);
        this.spread = spread;
        this.manors = manors;
        this.model = model;
    }

    public static List<Holder<StructureSet>> replace(List<Holder<StructureSet>> sets, ChunkGeneratorStructureState state) {
        var model = ContinentalDensity.model(state.randomState());
        if (model == null) return sets;

        var manors = sets.stream().map(holder -> holder.value().placement())
                .filter(ContinentalManorPlacement.class::isInstance).map(ContinentalManorPlacement.class::cast).findFirst();
        if (manors.isEmpty()) return sets;

        return sets.stream().map(holder -> {
            var set = holder.value();
            if (!holder.is(OUTPOSTS) || !(set.placement() instanceof RandomSpreadStructurePlacement placement)) return holder;
            return Holder.direct(new StructureSet(set.structures(), new ContinentalOutpostPlacement(placement, manors.get(), model)));
        }).toList();
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int chunkX, int chunkZ) {
        return spread.getPotentialStructureChunk(seed, chunkX, chunkZ);
    }

    @Override
    public net.minecraft.core.BlockPos getLocatePos(ChunkPos pos) {
        return spread.getLocatePos(pos);
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        if (!spread.isStructureChunk(state, chunkX, chunkZ)) return false;

        ChunkPos pos = new ChunkPos(chunkX, chunkZ);
        int x = pos.getMiddleBlockX(), z = pos.getMiddleBlockZ();
        var continent = model.continent(model.cellX(x), model.cellZ(z));
        var sample = model.sample(x, z);
        if (!sample.continent().equals(continent) || sample.mainlandDistance() < -32) return false;

        var manor = manors.siteAt(chunkX, chunkZ);
        // An unsuitable continent can omit the regional hub and its ring together.
        if (manor.isEmpty()) return false;

        double dx = x - manor.get().getMiddleBlockX();
        double dz = z - manor.get().getMiddleBlockZ();
        double angle = Math.atan2(dz, dx);
        double phase = (continent.identity() & 0xffffL) * (2.0 * Math.PI / 65_536.0);
        double radius = MID_RADIUS + 230 * Math.sin(3 * angle + phase) + 170 * Math.sin(5 * angle - phase);
        return Math.abs(Math.hypot(dx, dz) - radius) <= HALF_WIDTH;
    }
}
