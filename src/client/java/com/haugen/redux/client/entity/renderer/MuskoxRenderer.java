package com.haugen.redux.client.entity.renderer;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.Muskox;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public final class MuskoxRenderer extends MobRenderer<Muskox, MuskoxModel> {
    private static final ResourceLocation TEXTURE = MinecraftRedux.id("textures/entity/muskox/muskox_brown.png");

    public MuskoxRenderer(EntityRendererProvider.Context context) {
        super(context, new MuskoxModel(), 0.7F);
    }

    @Override
    public ResourceLocation getTextureLocation(Muskox muskox) {
        return TEXTURE;
    }
}
