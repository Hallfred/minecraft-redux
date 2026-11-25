package com.haugen.redux.client.entity.variant;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.drop.FarmAnimalVariant;
import com.haugen.redux.content.dye.SheepWoolDye;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import net.minecraft.client.model.SheepModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.SheepRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;

public final class VariantSheepRenderer extends SheepRenderer {
    private static final Map<FarmAnimalVariant, Coat> COATS = Map.of(
            FarmAnimalVariant.FUZZY, new Coat("fuzzy"),
            FarmAnimalVariant.INKY, new Coat("inky"),
            FarmAnimalVariant.LONG_NOSED, new Coat("long_nosed"),
            FarmAnimalVariant.PATCHED, new Coat("patched"),
            FarmAnimalVariant.ROCKY, new Coat("rocky"));
    private static final ResourceLocation DEFAULT_SHEARED = MinecraftRedux.id("textures/entity/sheep/sheared_color_overlay/default.png");

    VariantSheepRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new ShearedCoatLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(Sheep sheep) {
        ResourceLocation texture = FarmAnimalVariant.of(sheep).texture();
        return texture == null ? super.getTextureLocation(sheep) : texture;
    }

    public static ResourceLocation woolTexture(Sheep sheep, ResourceLocation fallback) {
        Coat coat = COATS.get(FarmAnimalVariant.of(sheep));
        return coat == null ? fallback : coat.wool();
    }

    private record Coat(ResourceLocation wool, ResourceLocation sheared) {
        private Coat(String name) {
            this(MinecraftRedux.id("textures/entity/sheep/wool/" + name + ".png"),
                    MinecraftRedux.id("textures/entity/sheep/sheared_color_overlay/" + name + ".png"));
        }
    }

    private static final class ShearedCoatLayer extends RenderLayer<Sheep, SheepModel<Sheep>> {
        private ShearedCoatLayer(VariantSheepRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Sheep sheep,
                           float limbSwing, float limbAmount, float tickDelta, float age, float yaw, float pitch) {
            if (!sheep.isSheared() || sheep.isInvisible()) return;
            var dye = SheepWoolDye.get(sheep);
            if (dye == null && sheep.getColor() == DyeColor.WHITE) return;
            int tint = dye == null ? Sheep.getColor(sheep.getColor()) : dye.woolTint();
            Coat coat = COATS.get(FarmAnimalVariant.of(sheep));
            ResourceLocation texture = coat == null ? DEFAULT_SHEARED : coat.sheared();
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCullZOffset(texture)),
                    light, LivingEntityRenderer.getOverlayCoords(sheep, 0), tint);
        }
    }
}
