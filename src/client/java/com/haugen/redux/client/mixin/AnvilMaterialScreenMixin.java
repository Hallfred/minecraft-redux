package com.haugen.redux.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilScreen.class)
abstract class AnvilMaterialScreenMixin extends ItemCombinerScreen<AnvilMenu> {
    protected AnvilMaterialScreenMixin(AnvilMenu menu, Inventory inventory, Component title, ResourceLocation background) {
        super(menu, inventory, title, background);
    }

    @WrapOperation(method = "renderLabels", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent redux$materialPrice(String key, Object[] arguments, Operation<MutableComponent> original) {
        return Component.literal("1 ").append(Component.translatable("item.minecraft.iron_ingot"));
    }

    @Inject(method = "renderBg", at = @At("RETURN"))
    private void redux$drawIronSlot(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY, CallbackInfo ci) {
        int x = this.leftPos + 7;
        int y = this.topPos + 17;
        graphics.fill(x, y, x + 18, y + 18, 0xFF404040);
        graphics.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }
}
