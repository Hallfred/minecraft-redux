package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList.Preset;

import java.util.List;
import java.util.function.Function;

/** Explicit climate cells in Minecraft's named multi-noise preset registry. */
public record AuthoredBiomePalette(List<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> cells)
        implements Preset.SourceProvider {
    private static final Codec<Climate.Parameter> RANGE = ExtraCodecs.intervalCodec(Codec.floatRange(-2, 2),
            "min", "max", (min, max) -> Float.compare(min, max) > 0
                    ? DataResult.error(() -> "Climate interval min " + min + " exceeds max " + max)
                    : DataResult.success(Climate.Parameter.span(min, max)),
            range -> encodeCoordinate(range.min()), range -> encodeCoordinate(range.max()));
    private static final Codec<Climate.ParameterPoint> POINT = RecordCodecBuilder.create(instance -> instance.group(
            RANGE.fieldOf("temperature").forGetter(Climate.ParameterPoint::temperature),
            RANGE.fieldOf("humidity").forGetter(Climate.ParameterPoint::humidity),
            RANGE.fieldOf("continentalness").forGetter(Climate.ParameterPoint::continentalness),
            RANGE.fieldOf("erosion").forGetter(Climate.ParameterPoint::erosion),
            RANGE.fieldOf("depth").forGetter(Climate.ParameterPoint::depth),
            RANGE.fieldOf("weirdness").forGetter(Climate.ParameterPoint::weirdness),
            Codec.floatRange(0, 1).xmap(Climate::quantizeCoord, AuthoredBiomePalette::encodeCoordinate)
                    .fieldOf("offset").forGetter(Climate.ParameterPoint::offset)
    ).apply(instance, Climate.ParameterPoint::new));
    private static final Codec<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> CELL = RecordCodecBuilder.create(instance -> instance.group(
            POINT.fieldOf("parameters").forGetter(Pair::getFirst),
            ResourceKey.codec(Registries.BIOME).fieldOf("biome").forGetter(Pair::getSecond)
    ).apply(instance, Pair::of));

    public AuthoredBiomePalette {
        cells = List.copyOf(cells);
    }

    @Override
    public <T> Climate.ParameterList<T> apply(Function<ResourceKey<Biome>, T> lookup) {
        return new Climate.ParameterList<>(cells.stream().map(cell -> cell.mapSecond(lookup)).toList());
    }

    private static float encodeCoordinate(long coordinate) {
        float value = Climate.unquantizeCoord(coordinate);
        // If division rounded toward zero across a boundary, move one representable
        // float back into the original bucket before vanilla truncates on decode.
        if (Climate.quantizeCoord(value) == coordinate) return value;
        return coordinate < 0 ? Math.nextDown(value) : Math.nextUp(value);
    }

    public static Codec<MultiNoiseBiomeSourceParameterList> extendCodec(Codec<MultiNoiseBiomeSourceParameterList> vanilla,
            Function<MultiNoiseBiomeSourceParameterList, Preset> preset) {
        Codec<MultiNoiseBiomeSourceParameterList> explicit = RecordCodecBuilder.create(instance -> instance.group(
                CELL.listOf(1, Integer.MAX_VALUE).fieldOf("biomes")
                        .forGetter(palette -> ((AuthoredBiomePalette) preset.apply(palette).provider()).cells()),
                RegistryOps.retrieveGetter(Registries.BIOME)
        ).apply(instance, (cells, biomes) -> new MultiNoiseBiomeSourceParameterList(
                new Preset(MinecraftRedux.id("authored"), new AuthoredBiomePalette(cells)), biomes)));
        return Codec.either(vanilla, explicit).xmap(Either::unwrap, palette ->
                preset.apply(palette).provider() instanceof AuthoredBiomePalette
                        ? Either.right(palette) : Either.left(palette));
    }
}
