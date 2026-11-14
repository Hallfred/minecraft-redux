package com.haugen.redux.worldgen.continent;

import com.haugen.redux.worldgen.SurfaceClimate;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** One seed and its immutable noise settings; no process-wide world or chunk cache. */
public final class ContinentalClimate {
    public static final class Seed {
        public final long seed;
        public final ContinentalModel model;
        private RandomState randomState;
        private NoiseGeneratorSettings settings;
        private final ConcurrentMap<MultiNoiseBiomeSource, SurfaceClimate> surfaces = new ConcurrentHashMap<>();

        Seed(long seed, ContinentalModel model) { this.seed = seed; this.model = model; }

        void initialize(RandomState randomState, NoiseGeneratorSettings settings) {
            this.randomState = randomState;
            this.settings = settings;
        }

        public SurfaceClimate surface(MultiNoiseBiomeSource source) {
            if (randomState == null) throw new IllegalStateException("Climate queried before RandomState initialization finished");
            return surfaces.computeIfAbsent(source, biomeSource -> new SurfaceClimate(biomeSource, randomState, settings, this));
        }
    }

    public static Seed seed(Climate.Sampler sampler) { return ContinentalDensity.climate(sampler); }

    private ContinentalClimate() {}
}
