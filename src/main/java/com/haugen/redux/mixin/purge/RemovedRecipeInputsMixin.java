package com.haugen.redux.mixin.purge;

import com.haugen.redux.content.removal.ReduxContentRemovalPolicy;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ReloadableServerResources.class)
public abstract class RemovedRecipeInputsMixin {
    @Shadow
    public abstract RecipeManager getRecipeManager();

    @Shadow
    public abstract ReloadableServerRegistries.Holder fullRegistries();

    @Inject(method = "updateRegistryTags()V", at = @At("TAIL"))
    private void redux$filterRecipesAfterTagsAreBound(CallbackInfo callback) {
        // Ingredient#getItems caches tag matches. Resolving them during RecipeManager.apply
        // permanently caches empty matches before tags have been bound on initial load.
        var manager = getRecipeManager();
        var registries = fullRegistries().get();
        var retained = manager.getRecipes().stream().filter(holder -> ReduxContentRemovalPolicy.INSTANCE
                .retainsRecipe(holder.id(), holder.value(), registries)).toList();
        manager.replaceRecipes(retained);
    }
}
