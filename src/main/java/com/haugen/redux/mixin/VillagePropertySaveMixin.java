package com.haugen.redux.mixin;

import com.haugen.redux.content.village.VillageProperty;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntity.class)
abstract class VillagePropertySaveMixin {
    @Unique private static final String VILLAGE_PROPERTY_ID = "ReduxVillagePropertyId";

    @Inject(method = "saveWithoutMetadata", at = @At("RETURN"))
    private void redux$saveVillageProperty(HolderLookup.Provider registries, CallbackInfoReturnable<CompoundTag> cir) {
        if ((Object) this instanceof VillageProperty.Source source && source.redux$propertyId() != null) {
            cir.getReturnValue().putUUID(VILLAGE_PROPERTY_ID, source.redux$propertyId());
        }
    }

    @Inject(method = "loadWithComponents", at = @At("HEAD"))
    private void redux$loadVillageProperty(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if ((Object) this instanceof VillageProperty.Source source) {
            source.redux$setPropertyId(tag.hasUUID(VILLAGE_PROPERTY_ID) ? tag.getUUID(VILLAGE_PROPERTY_ID) : null);
        }
    }
}
