package com.haugen.redux.client.mixin;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.advancement.AdvancementViewport;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AdvancementTab.class)
public abstract class ReduxAdvancementTabMixin {
    @Shadow @Final private AdvancementNode rootNode;
    @Shadow @Final private AdvancementWidget root;
    @Shadow private double scrollX;
    @Shadow private double scrollY;
    @Shadow private int minX;
    @Shadow private int minY;
    @Shadow private int maxX;
    @Shadow private int maxY;
    @Shadow private boolean centered;

    @Unique
    private boolean redux$isReduxTree() {
        return rootNode.holder().id().equals(MinecraftRedux.id("redux/root"));
    }

    @Inject(method = "drawContents", at = @At("HEAD"))
    private void redux$startAtRoot(GuiGraphics graphics, int x, int y, CallbackInfo ci) {
        if (!centered && redux$isReduxTree()) {
            scrollX = AdvancementViewport.pan(117 - root.getX() - 14, 0, minX, maxX, 234);
            scrollY = AdvancementViewport.pan(56 - root.getY() - 13, 0, minY, maxY, 113);
            centered = true;
        }
    }

    @Inject(method = "scroll", at = @At("HEAD"), cancellable = true)
    private void redux$panInAllDirections(double dx, double dy, CallbackInfo ci) {
        if (redux$isReduxTree()) {
            scrollX = AdvancementViewport.pan(scrollX, dx, minX, maxX, 234);
            scrollY = AdvancementViewport.pan(scrollY, dy, minY, maxY, 113);
            ci.cancel();
        }
    }
}
