package com.haugen.redux.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EndDragonFight.class)
public abstract class DragonSurfaceSafetyMixin {
    @Shadow @Final private ServerLevel level;

    @WrapOperation(method = "setDragonKilled(Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;)V",
            at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/dimension/end/EndDragonFight;previouslyKilled:Z", opcode = Opcodes.PUTFIELD))
    private void redux$announceSafeSurface(EndDragonFight fight, boolean killed, Operation<Void> original) {
        boolean firstKill = killed && !fight.hasPreviouslyKilledDragon();
        original.call(fight, killed);
        if (firstKill) level.getServer().getPlayerList().broadcastSystemMessage(
                Component.translatable("message.minecraft-redux.surface_safe").withStyle(net.minecraft.ChatFormatting.GRAY), false);
    }
}
