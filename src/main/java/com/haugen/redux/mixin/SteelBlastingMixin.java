package com.haugen.redux.mixin;

import com.haugen.redux.content.steel.SteelContent;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class SteelBlastingMixin {
    @Shadow private int litTime;
    @Unique private boolean redux$burningCharcoal;

    @WrapOperation(method = "serverTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;getBurnDuration(Lnet/minecraft/world/item/ItemStack;)I"))
    private static int redux$rememberFuel(AbstractFurnaceBlockEntity furnace, ItemStack fuel, Operation<Integer> original) {
        ((SteelBlastingMixin) (Object) furnace).redux$burningCharcoal = fuel.is(Items.CHARCOAL);
        return original.call(furnace, fuel);
    }

    @WrapOperation(method = "serverTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;canBurn(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/item/crafting/RecipeHolder;Lnet/minecraft/core/NonNullList;I)Z"))
    private static boolean redux$requireCharcoal(RegistryAccess registries, RecipeHolder<?> recipe,
            NonNullList<ItemStack> items, int maxStackSize, Operation<Boolean> original,
            Level level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity furnace) {
        if (furnace instanceof BlastFurnaceBlockEntity && recipe != null
                && recipe.value().getResultItem(registries).is(SteelContent.INGOT)) {
            var access = (SteelBlastingMixin) (Object) furnace;
            // The fuel slot may be empty or changed after ignition. Check the fuel actually burning.
            boolean charcoal = access.litTime > 0 ? access.redux$burningCharcoal : items.get(1).is(Items.CHARCOAL);
            if (!charcoal) return false;
        }
        return original.call(registries, recipe, items, maxStackSize);
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void redux$saveFuel(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        tag.putBoolean("reduxBurningCharcoal", redux$burningCharcoal);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void redux$loadFuel(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        redux$burningCharcoal = tag.getBoolean("reduxBurningCharcoal");
    }
}
