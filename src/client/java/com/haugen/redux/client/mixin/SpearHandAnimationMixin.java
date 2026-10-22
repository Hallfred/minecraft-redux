package com.haugen.redux.client.mixin;

import com.haugen.redux.spear.SpearItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class SpearHandAnimationMixin {
    @Shadow public abstract void renderItem(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
                                            boolean leftHand, PoseStack pose, MultiBufferSource buffers, int light);

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void redux$spearPose(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
                                 float swing, ItemStack stack, float equipped, PoseStack pose, MultiBufferSource buffers,
                                 int light, CallbackInfo ci) {
        if (!(stack.getItem() instanceof SpearItem)) return;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        boolean left = arm == HumanoidArm.LEFT;
        int side = left ? -1 : 1;
        pose.pushPose();
        pose.translate(side * 0.56, -0.52 - equipped * 0.6, -0.72);
        if (player.isUsingItem() && player.getUsedItemHand() == hand) {
            float raised = Math.min((player.getTicksUsingItem() + partialTick) / 10, 1);
            pose.translate(side * raised * 0.15, -raised * 0.075, -raised * 0.38);
            pose.mulPose(Axis.XP.rotationDegrees(-65 * raised));
        } else {
            float stab = (float) Math.sin(Math.PI * swing);
            pose.translate(0, -0.08 * stab, -0.5 * stab);
            pose.mulPose(Axis.XP.rotationDegrees(-25 * stab));
        }
        renderItem(player, stack, left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                left, pose, buffers, light);
        pose.popPose();
        ci.cancel();
    }
}
