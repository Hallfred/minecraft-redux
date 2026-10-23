package com.haugen.redux.client.content.spear;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.spear.SpearContent;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class SpearRendering {
    private SpearRendering() {}

    public static ResourceLocation modelId(ItemStack stack) {
        return MinecraftRedux.id("item/" + BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath() + "_in_hand");
    }

    public static BakedModel heldModel(ItemStack stack) {
        return ((FabricBakedModelManager) Minecraft.getInstance().getModelManager()).getModel(modelId(stack));
    }

    public static void register() {
        ModelLoadingPlugin.register(context -> SpearContent.SPEARS.forEach(spear -> context.addModels(modelId(spear.getDefaultInstance()))));
    }
}
