package com.haugen.redux.mixin.purge;

import com.haugen.redux.content.removal.CommandContentVisibility;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.ResourceOrTagKeyArgument;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ResourceOrTagKeyArgument.class)
public abstract class RemovedResourceOrTagKeyArgumentMixin<T> {
    @Shadow @Final ResourceKey<? extends Registry<T>> registryKey;

    @Inject(method = "parse(Lcom/mojang/brigadier/StringReader;)Lnet/minecraft/commands/arguments/ResourceOrTagKeyArgument$Result;", at = @At("RETURN"))
    private void redux$rejectRemovedTarget(StringReader reader, CallbackInfoReturnable<ResourceOrTagKeyArgument.Result<T>> cir)
            throws CommandSyntaxException {
        var key = cir.getReturnValue().unwrap().left();
        if (key.isPresent()) CommandContentVisibility.requireVisible(registryKey, key.get().location(), reader);
    }
}
