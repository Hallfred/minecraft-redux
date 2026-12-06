package com.haugen.redux.mixin;

import com.haugen.redux.worldgen.processor.VillageFoundationProcessor;
import com.haugen.redux.worldgen.processor.VillageRoadProcessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SinglePoolElement.class)
public abstract class VillageFoundationMixin {
    @Inject(method = "getSettings", at = @At("RETURN"))
    private void redux$extendBuildingFoundations(Rotation rotation, BoundingBox bounds, LiquidSettings liquids, boolean keepJigsaws,
                                                 CallbackInfoReturnable<StructurePlaceSettings> cir) {
        var element = (SinglePoolElement) (Object) this;
        ((SinglePoolElementAccessor) this).redux$template().left().ifPresent(id -> {
            if (element.getProjection() == StructureTemplatePool.Projection.RIGID) {
                if (VillageFoundationProcessor.appliesToManor(id)) {
                    cir.getReturnValue().addProcessor(VillageFoundationProcessor.MANOR);
                } else if (VillageFoundationProcessor.appliesTo(id)) {
                    cir.getReturnValue().addProcessor(VillageFoundationProcessor.INSTANCE);
                }
            }
            if (VillageRoadProcessor.appliesTo(id)) cir.getReturnValue().addProcessor(VillageRoadProcessor.INSTANCE);
        });
    }
}
