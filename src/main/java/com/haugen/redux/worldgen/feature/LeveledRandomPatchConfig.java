package com.haugen.redux.worldgen.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public record LeveledRandomPatchConfig(int tries, int xzSpread, int ySpread, Holder<PlacedFeature> feature) implements FeatureConfiguration {

  public static final Codec<LeveledRandomPatchConfig> CODEC = RecordCodecBuilder.create((instance) -> instance.group(Codec.intRange(1, 1024).optionalFieldOf("tries", 128).forGetter((config) -> config.tries), Codec.intRange(0, 16).optionalFieldOf("xz_spread", 7).forGetter((config) -> config.xzSpread), Codec.intRange(0, 64).optionalFieldOf("y_spread", 3).forGetter((config) -> config.ySpread), PlacedFeature.CODEC.fieldOf("feature").forGetter((config) -> config.feature)
  ).apply(instance, LeveledRandomPatchConfig::new));

  public LeveledRandomPatchConfig {
    if (tries < 1 || tries > 1024 || xzSpread < 0 || xzSpread > 16 || ySpread < 0 || ySpread > 64)
      throw new IllegalArgumentException("Patch limits: tries 1..1024, xz_spread 0..16, y_spread 0..64");
  }
}
