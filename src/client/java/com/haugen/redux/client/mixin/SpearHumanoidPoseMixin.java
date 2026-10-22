package com.haugen.redux.client.mixin;

import com.haugen.redux.spear.SpearItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public class SpearHumanoidPoseMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void redux$spearArm(LivingEntity entity, float walk, float speed, float age, float yaw, float pitch, CallbackInfo ci) {
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        boolean using = entity.isUsingItem() && entity.getUseItem().getItem() instanceof SpearItem;
        if (!using && !(entity.getMainHandItem().getItem() instanceof SpearItem && model.attackTime > 0)) return;
        HumanoidArm side = using && entity.getUsedItemHand() == net.minecraft.world.InteractionHand.OFF_HAND ? entity.getMainArm().getOpposite() : entity.getMainArm();
        var arm = side == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        arm.xRot = -(float) Math.PI / 2 + model.head.xRot + (using ? 0.3F : 0.7F);
        arm.yRot = model.head.yRot;
    }
}
