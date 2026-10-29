package com.haugen.redux.client.entity.renderer;

import com.haugen.redux.client.entity.feature.TuffGolemClosedEyesRenderer;
import com.haugen.redux.client.entity.feature.TuffGolemClothFeatureRenderer;
import com.haugen.redux.client.entity.feature.TuffGolemHeldItemFeatureRenderer;
import com.haugen.redux.client.entity.model.TuffGolemEntityModel;
import com.haugen.redux.client.registry.ReduxEntityModelLayers;
import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.TuffGolemEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

@SuppressWarnings({"rawtypes", "unchecked"})

public final class TuffGolemEntityRenderer extends MobRenderer<TuffGolemEntity, TuffGolemEntityModel<TuffGolemEntity>> {
    private static final ResourceLocation TEXTURE = MinecraftRedux.id("textures/entity/tuff_golem/tuff_golem.png");

    public TuffGolemEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new TuffGolemEntityModel(context.bakeLayer(ReduxEntityModelLayers.TUFF_GOLEM_LAYER)), 0.3F);
        this.addLayer(new TuffGolemClosedEyesRenderer(this));
        this.addLayer(new TuffGolemClothFeatureRenderer(this));
        this.addLayer(new TuffGolemHeldItemFeatureRenderer(
                this,

                context.getItemInHandRenderer()

        ));
    }

    @Override

    public ResourceLocation getTextureLocation(TuffGolemEntity tuffGolem) {
        return TEXTURE;
    }
}