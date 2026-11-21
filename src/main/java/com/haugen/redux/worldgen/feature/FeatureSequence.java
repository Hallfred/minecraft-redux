package com.haugen.redux.worldgen.feature;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.util.List;
import java.util.stream.Stream;

public final class FeatureSequence extends Feature<FeatureSequence.Config> {
    public record Config(List<Holder<PlacedFeature>> features) implements FeatureConfiguration {
        static final Codec<Config> CODEC = PlacedFeature.CODEC.listOf().fieldOf("features")
                .xmap(Config::new, Config::features).codec();

        public Config {
            features = List.copyOf(features);
        }

        @Override
        public Stream<ConfiguredFeature<?, ?>> getFeatures() {
            return features.stream().flatMap(feature -> feature.value().getFeatures());
        }
    }

    public FeatureSequence() { super(Config.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        boolean placed = false;
        for (var feature : context.config().features()) {
            placed |= feature.value().place(context.level(), context.chunkGenerator(), context.random(), context.origin());
        }
        return placed;
    }
}
