package com.haugen.redux.mixin.purge;

import com.haugen.redux.content.removal.CommandContentVisibility;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.ResourceKeyArgument;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ResourceKeyArgument.class)
public abstract class RemovedResourceKeyArgumentMixin<T> {
    @Shadow @Final ResourceKey<? extends Registry<T>> registryKey;

    @Inject(method = "parse(Lcom/mojang/brigadier/StringReader;)Lnet/minecraft/resources/ResourceKey;", at = @At("RETURN"))
    private void redux$rejectRemovedKey(StringReader reader, CallbackInfoReturnable<ResourceKey<T>> cir) throws CommandSyntaxException {
        CommandContentVisibility.requireVisible(registryKey, cir.getReturnValue().location(), reader);
    }
}
