package com.haugen.redux.client.mixin;

import com.haugen.redux.content.removal.CommandContentVisibility;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

@Mixin(ClientSuggestionProvider.class)
public abstract class RemovedClientRegistrySuggestionsMixin {
    @Inject(method = "suggestRegistryElements", at = @At("HEAD"), cancellable = true)
    private void redux$visibleRegistrySuggestions(ResourceKey<? extends Registry<?>> key,
            SharedSuggestionProvider.ElementSuggestionType type, SuggestionsBuilder builder, CommandContext<?> context,
            CallbackInfoReturnable<CompletableFuture<Suggestions>> cir) {
        if (!CommandContentVisibility.filters(key)) return;
        var client = (ClientSuggestionProvider) (Object) this;
        // Registries not sent to the client retain vanilla's request to the server.
        var registry = client.registryAccess().registry(key);
        if (registry.isPresent()) {
            CommandContentVisibility.suggest(registry.get(), type, builder);
            cir.setReturnValue(builder.buildFuture());
        }
    }
}
