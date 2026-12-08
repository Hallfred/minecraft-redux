package com.haugen.redux.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantmentScreen.class)
public abstract class DeterministicEnchantingScreenMixin extends AbstractContainerScreen<EnchantmentMenu> {
    protected DeterministicEnchantingScreenMixin(EnchantmentMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @ModifyExpressionValue(method = "renderBg", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/player/LocalPlayer;experienceLevel:I"))
    private int redux$ignoreExperienceLevel(int experienceLevel) {
        return Integer.MAX_VALUE;
    }

    @ModifyExpressionValue(method = "renderBg", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/EnchantmentMenu;getGoldCount()I"))
    private int redux$requireOneMedium(int count) {
        return count > 0 ? 3 : 0;
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;renderComponentTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;II)V"))
    private void redux$showMaterialCosts(GuiGraphics graphics, Font font, List<Component> vanillaLines, int x, int y,
                                         Operation<Void> original) {
        var medium = this.menu.getSlot(1).getItem();
        var catalyst = this.menu.slots.getLast().getItem();
        if (medium.isEmpty() || catalyst.isEmpty()) {
            original.call(graphics, font, List.of(vanillaLines.getFirst()), x, y);
            return;
        }
        original.call(graphics, font, List.of(vanillaLines.getFirst(),
                Component.literal("1 ").append(medium.getHoverName()),
                Component.literal("1 ").append(catalyst.getHoverName())), x, y);
    }
}
