package com.haugen.redux.mixin;

import com.haugen.redux.registry.ReduxBiomes;
import com.haugen.redux.worldgen.ReduxBiomePlacement;
import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

@Mixin(OverworldBiomeBuilder.class)
abstract class OverworldBiomeBuilderMixin {
	@Inject(method = "addUndergroundBiomes", at = @At("TAIL"))
	private void redux$sulfurCaves(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer, CallbackInfo ci) {
		consumer.accept(Pair.of(Climate.parameters(Climate.Parameter.span(0.35F, 0.7F),
				Climate.Parameter.span(-0.72F, -0.45F), Climate.Parameter.span(0.35F, 0.78F),
				Climate.Parameter.span(-0.2F, 0.45F), Climate.Parameter.span(0.35F, 0.82F),
				Climate.Parameter.span(0.3F, 0.8F), 0.005F), ReduxBiomes.SULFUR_CAVES));
	}

	@Inject(method = "addSurfaceBiome", at = @At("HEAD"), cancellable = true)
	private void redux$mediterraneanTransition(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer,
			Climate.Parameter temperature, Climate.Parameter humidity, Climate.Parameter continentalness,
			Climate.Parameter erosion, Climate.Parameter weirdness, float offset, ResourceKey<Biome> biome, CallbackInfo ci) {
		if (ReduxBiomePlacement.emit(consumer, biome, temperature, humidity, continentalness, erosion, weirdness, offset)) {
			ci.cancel();
			return;
		}
		if ((!biome.equals(Biomes.SAVANNA) && !biome.equals(Biomes.SAVANNA_PLATEAU))
				|| temperature.min() != Climate.quantizeCoord(0.2F) || temperature.max() != Climate.quantizeCoord(0.55F)) return;

		// Split existing land entries, preserving their terrain, river, coast, and cave boundaries.
		// The hotter half remains vanilla savanna; the cooler half bridges toward temperate biomes.
		ResourceKey<Biome> mediterranean = ReduxBiomes.GRAPEVINE_FIELDS;
		for (float depth : new float[]{0, 1}) {
			consumer.accept(Pair.of(Climate.parameters(Climate.Parameter.span(0.2F, 0.4F), humidity,
					continentalness, erosion, Climate.Parameter.point(depth), weirdness, offset), mediterranean));
			consumer.accept(Pair.of(Climate.parameters(Climate.Parameter.span(0.4F, 0.55F), humidity,
					continentalness, erosion, Climate.Parameter.point(depth), weirdness, offset), biome));
		}
		ci.cancel();
	}
}
