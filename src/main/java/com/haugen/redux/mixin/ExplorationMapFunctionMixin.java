package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.ExplorationMaps;
import com.haugen.redux.worldgen.StructureMapLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.ExplorationMapFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ExplorationMapFunction.class)
public abstract class ExplorationMapFunctionMixin {
    @Shadow @Final private TagKey<Structure> destination;
    @Shadow @Final private Holder<MapDecorationType> mapDecoration;
    @Shadow @Final private byte zoom;
    @Shadow @Final private int searchRadius;
    @Shadow @Final private boolean skipKnownStructures;

    @Inject(method = "run", at = @At("HEAD"), cancellable = true)
    private void redux$queueMapSearch(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        if (!stack.is(Items.MAP)) return;
        if (StructureMapLoot.active()) {
            // Reject before allocating a map ID or queuing any structure generation/search.
            // Later loot functions can still set names/components; never give them the shared EMPTY singleton.
            cir.setReturnValue(new ItemStack(Items.AIR, 0));
            return;
        }
        var origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin != null) cir.setReturnValue(ExplorationMaps.create(context.getLevel(), BlockPos.containing(origin),
                destination, mapDecoration, zoom, searchRadius, skipKnownStructures));
    }
}
