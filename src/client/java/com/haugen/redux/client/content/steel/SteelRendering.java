package com.haugen.redux.client.content.steel;

import com.haugen.redux.content.steel.SteelContent;
import com.haugen.redux.item.CompoundBowItem;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;

public final class SteelRendering {
    private SteelRendering() {}

    public static void register() {
        ItemProperties.register(SteelContent.COMPOUND_BOW, ResourceLocation.withDefaultNamespace("pull"),
                (stack, level, entity, seed) -> entity != null && entity.getUseItem() == stack
                        ? (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / (float) CompoundBowItem.DRAW_TICKS : 0);
        ItemProperties.register(SteelContent.COMPOUND_BOW, ResourceLocation.withDefaultNamespace("pulling"),
                (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1 : 0);
    }
}
