package com.haugen.redux.client.entity.renderer;

import com.haugen.redux.client.entity.model.RascalEntityModel;
import com.haugen.redux.client.registry.ReduxEntityModelLayers;
import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.RascalEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

@SuppressWarnings({"rawtypes", "unchecked"})

public final class RascalEntityRenderer extends MobRenderer<RascalEntity, RascalEntityModel<RascalEntity>> {
    private static final ResourceLocation TEXTURE = MinecraftRedux.id("textures/entity/rascal/rascal.png");

    public RascalEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new RascalEntityModel(context.bakeLayer(ReduxEntityModelLayers.RASCAL_LAYER)), 0.5F);
    }

    @Override

    public ResourceLocation getTextureLocation(RascalEntity rascal) {
        return TEXTURE;
    }
}
