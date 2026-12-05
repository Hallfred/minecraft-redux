package com.haugen.redux.worldgen.continent;

import com.haugen.redux.MinecraftRedux;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

/** Serializable density fields, bound to one seed before vanilla wires its noise graph. */
public final class ContinentalDensity implements DensityFunction.SimpleFunction {
    public static final KeyDispatchDataCodec<ContinentalDensity> CODEC = KeyDispatchDataCodec.of(RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.fieldOf("field").forGetter(value -> value.field),
            ContinentSettings.CODEC.optionalFieldOf("settings", ContinentSettings.DEFAULT).forGetter(value -> value.settings)
    ).apply(instance, ContinentalDensity::new)));
    private final String field;
    private final ContinentSettings settings;
    private final ContinentalModel model;
    private final ContinentalClimate.Seed climate;

    public ContinentalDensity(String field, ContinentSettings settings) { this(field, settings, null); }
    private ContinentalDensity(String field, ContinentSettings settings, ContinentalClimate.Seed climate) {
        if (!java.util.Set.of("continents", "temperature", "humidity", "erosion", "ridges", "river_cut", "river_wet").contains(field))
            throw new IllegalArgumentException("Unknown continental field: " + field);
        this.field = field; this.settings = settings; this.climate = climate; this.model = climate == null ? null : climate.model;
    }
    public static void register() {
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, MinecraftRedux.id("continental"), CODEC.codec());
    }
    private static DensityFunction unwrap(DensityFunction function) {
        while (function instanceof DensityFunctions.HolderHolder holder) function = holder.function().value();
        return function;
    }
    public static NoiseRouter bind(NoiseRouter router, long seed) {
        if (!(unwrap(router.temperature()) instanceof ContinentalDensity marker)) return router;
        var model = new ContinentalModel(seed, marker.settings);
        var climate = new ContinentalClimate.Seed(seed, model);
        return router.mapAll(function -> function instanceof ContinentalDensity density
                ? new ContinentalDensity(density.field, marker.settings, climate) : function);
    }
    public static void initializeClimate(RandomState state, NoiseGeneratorSettings settings) {
        var climate = climate(state.sampler());
        if (climate != null) climate.initialize(state, settings);
    }
    static ContinentalClimate.Seed climate(net.minecraft.world.level.biome.Climate.Sampler sampler) {
        return unwrap(sampler.temperature()) instanceof ContinentalDensity density ? density.climate : null;
    }
    public static ContinentalModel model(RandomState state) {
        return unwrap(state.sampler().temperature()) instanceof ContinentalDensity density ? density.model : null;
    }
    @Override public double compute(FunctionContext context) {
        if (model == null) throw new IllegalStateException("Continental density evaluated before seed binding");
        var sample = model.sample(context.blockX(), context.blockZ());
        return switch (field) {
            case "continents" -> sample.continentalness();
            case "temperature" -> sample.temperature();
            case "humidity" -> sample.humidity();
            case "erosion" -> sample.erosion();
            case "ridges" -> sample.weirdness();
            case "river_cut" -> Math.max(ContinentalModel.clamp((60.0 - context.blockY()) / 18, -1, 1),
                    ContinentalModel.clamp((sample.riverDistance() - ContinentalModel.RIVER_CHANNEL_RADIUS
                            - Math.max(0, context.blockY() - 63) * 0.65) / 24, -1, 1));
            // Include nearby aquifer centers, not just the channel's visible cross section.
            case "river_wet" -> sample.riverDistance() < 120 && context.blockY() >= 16 && context.blockY() <= 112 ? 1 : 0;
            default -> throw new IllegalStateException(field);
        };
    }
    @Override public double minValue() { return field.equals("continents") ? -1.2 : -1; }
    @Override public double maxValue() { return 1; }
    @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
