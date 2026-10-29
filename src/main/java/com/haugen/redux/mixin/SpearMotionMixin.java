package com.haugen.redux.mixin;

import com.haugen.redux.content.spear.SpearMotion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class SpearMotionMixin implements SpearMotion {
    @Unique
    private boolean redux$hasSpearPosition;
    @Unique
    private double redux$previousSpearX, redux$previousSpearY, redux$previousSpearZ;
    @Unique
    private double redux$spearVelocityX, redux$spearVelocityY, redux$spearVelocityZ;

    @Inject(method = "baseTick", at = @At("HEAD"))
    private void redux$sampleMotion(CallbackInfo ci) {
        Entity entity = (Entity) (Object) this;
        if (entity.level().isClientSide()) return;
        if (!(entity instanceof LivingEntity) && !entity.isVehicle()) {
            redux$hasSpearPosition = false;
            redux$spearVelocityX = redux$spearVelocityY = redux$spearVelocityZ = 0;
            return;
        }
        if (redux$hasSpearPosition) {
            double dx = entity.getX() - redux$previousSpearX;
            double dy = entity.getY() - redux$previousSpearY;
            double dz = entity.getZ() - redux$previousSpearZ;
            boolean valid = dx * dx + dy * dy + dz * dz <= 16;
            redux$spearVelocityX = valid ? dx : 0;
            redux$spearVelocityY = valid ? dy : 0;
            redux$spearVelocityZ = valid ? dz : 0;
        }
        redux$previousSpearX = entity.getX();
        redux$previousSpearY = entity.getY();
        redux$previousSpearZ = entity.getZ();
        redux$hasSpearPosition = true;
    }

    @Override
    public Vec3 redux$spearMotion() {
        return redux$spearVelocityX == 0 && redux$spearVelocityY == 0 && redux$spearVelocityZ == 0 ? Vec3.ZERO
                : new Vec3(redux$spearVelocityX, redux$spearVelocityY, redux$spearVelocityZ);
    }
}
