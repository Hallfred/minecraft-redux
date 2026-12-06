package com.haugen.redux.mixin;

import com.haugen.redux.content.village.VillageProperty;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(RandomizableContainerBlockEntity.class)
abstract class VillagePropertyContainerMixin implements VillageProperty.Source {
    @Shadow protected ResourceKey<LootTable> lootTable;
    @Unique private UUID redux$propertyId;

    @Override
    public UUID redux$propertyId() {
        return redux$propertyId;
    }

    @Override
    public void redux$setPropertyId(UUID id) {
        redux$propertyId = id;
    }

    @Inject(method = "setLootTable", at = @At("HEAD"))
    private void redux$identifyVillageLoot(ResourceKey<LootTable> nextTable, CallbackInfo ci) {
        Object container = this;
        if (nextTable == null && (container instanceof ChestBlockEntity || container instanceof BarrelBlockEntity)
                && VillageProperty.isVillageLoot(lootTable)) {
            redux$propertyId = UUID.randomUUID();
        }
    }
}
