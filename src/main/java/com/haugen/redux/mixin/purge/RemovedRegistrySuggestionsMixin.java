package com.haugen.redux.mixin.purge;

import com.haugen.redux.content.removal.CommandContentVisibility;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

@Mixin(CommandSourceStack.class)
public abstract class RemovedRegistrySuggestionsMixin {
    @Inject(method = "suggestRegistryElements", at = @At("HEAD"), cancellable = true)
    private void redux$visibleRegistrySuggestions(ResourceKey<? extends Registry<?>> key,
            SharedSuggestionProvider.ElementSuggestionType type, SuggestionsBuilder builder, CommandContext<?> context,
            CallbackInfoReturnable<CompletableFuture<Suggestions>> cir) {
        if (!CommandContentVisibility.filters(key)) return;
        var source = (CommandSourceStack) (Object) this;
        source.registryAccess().registry(key).ifPresent(registry -> CommandContentVisibility.suggest(registry, type, builder));
        cir.setReturnValue(builder.buildFuture());
    }
}
