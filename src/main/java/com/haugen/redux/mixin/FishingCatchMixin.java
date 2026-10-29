package com.haugen.redux.mixin;

import com.haugen.redux.content.food.FishingContent;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FishingHook.class)
public abstract class FishingCatchMixin {
    @ModifyExpressionValue(method = "retrieve(Lnet/minecraft/world/item/ItemStack;)I", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<ItemStack> redux$catchSound(ObjectArrayList<ItemStack> catches) {
        var player = ((FishingHook) (Object) this).getPlayerOwner();
        if (player != null) FishingContent.caught(player, catches);
        return catches;
    }
}
