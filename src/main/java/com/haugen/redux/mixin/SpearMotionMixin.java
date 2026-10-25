package com.haugen.redux.mixin;

import com.haugen.redux.content.spear.SpearMotion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class SpearMotionMixin implements SpearMotion {
    @Unique
    private Vec3 redux$previousSpearPosition;
    @Unique
    private Vec3 redux$spearVelocity = Vec3.ZERO;

    @Inject(method = "baseTick", at = @At("HEAD"))
    private void redux$sampleMotion(CallbackInfo ci) {
        Entity entity = (Entity) (Object) this;
        Vec3 position = entity.position();
        if (redux$previousSpearPosition != null) {
            Vec3 movement = position.subtract(redux$previousSpearPosition);
            redux$spearVelocity = movement.lengthSqr() <= 16 ? movement : Vec3.ZERO;
        }
        redux$previousSpearPosition = position;
    }

    @Override
    public Vec3 redux$spearMotion() {
        return redux$spearVelocity;
    }
}
