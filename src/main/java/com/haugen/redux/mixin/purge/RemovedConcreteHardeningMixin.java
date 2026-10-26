package com.haugen.redux.mixin.purge;

import com.haugen.redux.content.removal.ReduxContentRemovalPolicy;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ConcretePowderBlock;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ConcretePowderBlock.class)
public abstract class RemovedConcreteHardeningMixin {
    @ModifyExpressionValue(method = {"onLand", "getStateForPlacement", "updateShape"},
            at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/block/ConcretePowderBlock;concrete:Lnet/minecraft/world/level/block/Block;", opcode = Opcodes.GETFIELD))
    private Block redux$preventRemovedConcrete(Block concrete) {
        return ReduxContentRemovalPolicy.INSTANCE.removesBlock(concrete) ? (Block) (Object) this : concrete;
    }
}
