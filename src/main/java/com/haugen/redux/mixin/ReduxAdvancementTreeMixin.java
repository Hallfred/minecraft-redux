package com.haugen.redux.mixin;

import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(ServerAdvancementManager.class)
public abstract class ReduxAdvancementTreeMixin {
    // Recipe unlock advancements remain active, but vanilla progression tabs are replaced.
    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("HEAD"))
    private void redux$replaceVanillaTree(Map<ResourceLocation, JsonElement> json, ResourceManager resources,
                                          ProfilerFiller profiler, CallbackInfo ci) {
        json.keySet().removeIf(id -> id.getNamespace().equals("minecraft") && !id.getPath().startsWith("recipes/"));
    }

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("TAIL"))
    private void redux$positionTree(Map<ResourceLocation, JsonElement> json, ResourceManager resources,
                                    ProfilerFiller profiler, CallbackInfo ci) {
        var manager = (ServerAdvancementManager) (Object) this;
        json.forEach((id, element) -> {
            if (!id.getNamespace().equals("minecraft-redux") || !id.getPath().startsWith("redux/")) return;
            var holder = manager.get(id);
            var position = element.getAsJsonObject().getAsJsonArray("redux_position");
            if (holder != null && position != null && position.size() == 2) {
                holder.value().display().ifPresent(display -> display.setLocation(position.get(0).getAsFloat(), position.get(1).getAsFloat()));
            }
        });
    }
}
