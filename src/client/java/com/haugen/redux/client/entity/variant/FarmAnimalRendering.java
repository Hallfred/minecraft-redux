package com.haugen.redux.client.entity.variant;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.drop.FarmAnimalVariant;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.ChickenModel;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.model.PigModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.FrogRenderer;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.frog.Frog;

public final class FarmAnimalRendering {
    private FarmAnimalRendering() {
    }

    public static void register() {
        EntityRendererRegistry.register(EntityType.COW, VariantCowRenderer::new);
        EntityRendererRegistry.register(EntityType.PIG, VariantPigRenderer::new);
        EntityRendererRegistry.register(EntityType.CHICKEN, VariantChickenRenderer::new);
        EntityRendererRegistry.register(EntityType.SHEEP, VariantSheepRenderer::new);
        EntityRendererRegistry.register(EntityType.FROG, VariantFrogRenderer::new);
    }

    private static final class VariantCowRenderer extends CowRenderer {
        private static final ResourceLocation WARM = MinecraftRedux.id("textures/entity/cow/warm_cow.png");
        private static final ResourceLocation COLD = MinecraftRedux.id("textures/entity/cow/cold_cow.png");
        private final CowModel<Cow> warm = new CowModel<>(FarmAnimalModels.cow(FarmAnimalVariant.WARM));
        private final CowModel<Cow> cold = new CowModel<>(FarmAnimalModels.cow(FarmAnimalVariant.COLD));

        VariantCowRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(Cow cow) {
            FarmAnimalVariant variant = FarmAnimalVariant.of(cow);
            return switch (variant) {
                case WARM -> WARM;
                case COLD -> COLD;
                case TEMPERATE -> super.getTextureLocation(cow);
                default -> variant.texture();
            };
        }

        @Override
        public void render(Cow cow, float yaw, float tickDelta, PoseStack pose, MultiBufferSource buffers, int light) {
            CowModel<Cow> base = model;
            model = switch (FarmAnimalVariant.of(cow)) {
                case WARM -> warm;
                case COLD -> cold;
                default -> base;
            };
            try {
                super.render(cow, yaw, tickDelta, pose, buffers, light);
            } finally {
                model = base;
            }
        }
    }

    private static final class VariantPigRenderer extends PigRenderer {
        private static final ResourceLocation WARM = MinecraftRedux.id("textures/entity/pig/warm_pig.png");
        private static final ResourceLocation COLD = MinecraftRedux.id("textures/entity/pig/cold_pig.png");
        private final PigModel<Pig> cold = new PigModel<>(FarmAnimalModels.coldPig());

        VariantPigRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(Pig pig) {
            FarmAnimalVariant variant = FarmAnimalVariant.of(pig);
            return switch (variant) {
                case WARM -> WARM;
                case COLD -> COLD;
                case TEMPERATE -> super.getTextureLocation(pig);
                default -> variant.texture();
            };
        }

        @Override
        public void render(Pig pig, float yaw, float tickDelta, PoseStack pose, MultiBufferSource buffers, int light) {
            PigModel<Pig> base = model;
            if (FarmAnimalVariant.of(pig) == FarmAnimalVariant.COLD) model = cold;
            try {
                super.render(pig, yaw, tickDelta, pose, buffers, light);
            } finally {
                model = base;
            }
        }
    }

    private static final class VariantChickenRenderer extends ChickenRenderer {
        private static final ResourceLocation WARM = MinecraftRedux.id("textures/entity/chicken/warm_chicken.png");
        private static final ResourceLocation COLD = MinecraftRedux.id("textures/entity/chicken/cold_chicken.png");
        private final ChickenModel<Chicken> cold = new ChickenModel<>(FarmAnimalModels.chicken(false));
        private final ChickenModel<Chicken> cluckshroom = new ChickenModel<>(FarmAnimalModels.chicken(true));

        VariantChickenRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(Chicken chicken) {
            FarmAnimalVariant variant = FarmAnimalVariant.of(chicken);
            return switch (variant) {
                case WARM -> WARM;
                case COLD -> COLD;
                case TEMPERATE -> super.getTextureLocation(chicken);
                default -> variant.texture();
            };
        }

        @Override
        public void render(Chicken chicken, float yaw, float tickDelta, PoseStack pose, MultiBufferSource buffers, int light) {
            ChickenModel<Chicken> base = model;
            model = switch (FarmAnimalVariant.of(chicken)) {
                case COLD -> cold;
                case CLUCKSHROOM -> cluckshroom;
                default -> base;
            };
            try {
                super.render(chicken, yaw, tickDelta, pose, buffers, light);
            } finally {
                model = base;
            }
        }
    }

    private static final class VariantFrogRenderer extends FrogRenderer {
        VariantFrogRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(Frog frog) {
            ResourceLocation texture = FarmAnimalVariant.of(frog).texture();
            return texture == null ? super.getTextureLocation(frog) : texture;
        }
    }
}
