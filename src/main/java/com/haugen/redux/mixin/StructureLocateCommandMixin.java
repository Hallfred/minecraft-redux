package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.StructureLocateSearch;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ResourceOrTagKeyArgument;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.LocateCommand;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocateCommand.class)
public abstract class StructureLocateCommandMixin {
    @Inject(method = "locateStructure", at = @At("HEAD"), cancellable = true)
    private static void redux$searchBetweenTicks(CommandSourceStack source, ResourceOrTagKeyArgument.Result<Structure> target,
                                                CallbackInfoReturnable<Integer> cir) throws CommandSyntaxException {
        var registry = source.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        HolderSet<Structure> holders = target.unwrap().map(key -> registry.getHolder(key).map(HolderSet::direct), registry::getTag)
                .orElseThrow(() -> new DynamicCommandExceptionType(value -> Component.translatableEscape("commands.locate.structure.invalid", value))
                        .create(target.asPrintable()));
        StructureLocateSearch.locate(source, target, holders);
        cir.setReturnValue(1);
    }
}
