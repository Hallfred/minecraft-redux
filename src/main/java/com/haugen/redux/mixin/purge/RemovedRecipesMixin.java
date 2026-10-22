package com.haugen.redux.mixin.purge;

import com.google.gson.JsonElement;
import com.haugen.redux.content.ReduxContentRemovalPolicy;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;
import java.util.Map;

@Mixin(RecipeManager.class)
public abstract class RemovedRecipesMixin {
    @Shadow @Final private HolderLookup.Provider registries;
    @Shadow public abstract Collection<RecipeHolder<?>> getRecipes();
    @Shadow public abstract void replaceRecipes(Iterable<RecipeHolder<?>> recipes);

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("HEAD"))
    private void redux$removeRecipeIds(Map<ResourceLocation, JsonElement> json, ResourceManager resources,
                                       ProfilerFiller profiler, CallbackInfo callback) {
        json.keySet().removeIf(ReduxContentRemovalPolicy.INSTANCE.recipes()::contains);
    }

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("TAIL"))
    private void redux$removeRecipesUsingRemovedContent(Map<ResourceLocation, JsonElement> json, ResourceManager resources,
                                                       ProfilerFiller profiler, CallbackInfo callback) {
        var retained = getRecipes().stream().filter(holder -> !ReduxContentRemovalPolicy.INSTANCE
                .removesRecipe(holder.id(), holder.value(), registries)).toList();
        replaceRecipes(retained);
    }
}
