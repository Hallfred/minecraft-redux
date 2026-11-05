package com.haugen.redux.mixin.purge;

import com.haugen.redux.content.removal.CommandContentVisibility;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.synchronization.SuggestionProviders;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(SuggestionProviders.class)
public abstract class RemovedSummonSuggestionsMixin {
    @WrapMethod(method = "register")
    private static <S extends SharedSuggestionProvider> SuggestionProvider<S> redux$filterSummonSuggestions(
            ResourceLocation id, SuggestionProvider<SharedSuggestionProvider> provider, Operation<SuggestionProvider<S>> original) {
        if (id.getNamespace().equals("minecraft") && id.getPath().equals("summonable_entities")) {
            SuggestionProvider<SharedSuggestionProvider> filtered = (context, builder) -> provider.getSuggestions(context, builder)
                    .thenApply(CommandContentVisibility::filterEntitySuggestions);
            return original.call(id, filtered);
        }
        return original.call(id, provider);
    }
}
