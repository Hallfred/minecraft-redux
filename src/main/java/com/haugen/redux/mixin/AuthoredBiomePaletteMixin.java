package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.AuthoredBiomePalette;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Codec;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MultiNoiseBiomeSourceParameterList.class)
abstract class AuthoredBiomePaletteMixin {
    @Shadow @Final
    private MultiNoiseBiomeSourceParameterList.Preset preset;

    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target =
            "Lcom/mojang/serialization/codecs/RecordCodecBuilder;create(Ljava/util/function/Function;)Lcom/mojang/serialization/Codec;"))
    private static Codec<MultiNoiseBiomeSourceParameterList> redux$allowExplicitClimateCells(
            Codec<MultiNoiseBiomeSourceParameterList> vanilla) {
        return AuthoredBiomePalette.extendCodec(vanilla, palette -> ((AuthoredBiomePaletteMixin) (Object) palette).preset);
    }
}
