package com.haugen.redux.client.entity.renderer;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.BrownBear;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public final class BrownBearRenderer extends MobRenderer<BrownBear, QuadrupedModel<BrownBear>> {
    private static final ResourceLocation TEXTURE = MinecraftRedux.id("textures/entity/bear/brown_bear.png");
    private static final ResourceLocation HONEYED = MinecraftRedux.id("textures/entity/bear/brown_bear_honey.png");

    public BrownBearRenderer(EntityRendererProvider.Context context) {
        super(context, new BrownBearModel(context.bakeLayer(ModelLayers.PANDA)), 0.9F);
    }

    @Override
    public ResourceLocation getTextureLocation(BrownBear bear) {
        return bear.isHoneyed() ? HONEYED : TEXTURE;
    }

    private static final class BrownBearModel extends QuadrupedModel<BrownBear> {
        BrownBearModel(ModelPart root) {
            super(root, true, 23F, 4.8F, 2.7F, 3F, 49);
        }
    }
}
