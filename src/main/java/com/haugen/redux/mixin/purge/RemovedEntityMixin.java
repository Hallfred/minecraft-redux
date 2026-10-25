package com.haugen.redux.mixin.purge;

import com.haugen.redux.content.removal.ReduxContentRemovalPolicy;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PersistentEntitySectionManager.class)
public abstract class RemovedEntityMixin {
    @Inject(method = "addEntity(Lnet/minecraft/world/level/entity/EntityAccess;Z)Z", at = @At("HEAD"), cancellable = true)
    private void redux$rejectNewRemovedEntity(EntityAccess access, boolean existing,
                                              CallbackInfoReturnable<Boolean> callback) {
        // Covers fresh spawns, spawners, summons and worldgen additions.
        // Existing saved entities remain loadable; this is not a world-deletion tool.
        if (!existing && access instanceof Entity entity && ReduxContentRemovalPolicy.INSTANCE.removesEntity(entity.getType())) {
            callback.setReturnValue(false);
        }
    }
}
