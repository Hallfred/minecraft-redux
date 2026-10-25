package com.haugen.redux.client.entity.feature;

import com.haugen.redux.client.entity.model.BarnacleEntityModel;
import com.haugen.redux.content.mobs.FriendsAndFoes;
import com.haugen.redux.entity.BarnacleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.stream.IntStream;


public final class BarnacleKelpHeadFeatureRenderer extends RenderLayer<BarnacleEntity, BarnacleEntityModel<BarnacleEntity>> {
    private static final int KELP_HEAD_TEXTURE_FRAMES = 20;
    private static final List<ResourceLocation> KELP_HEAD_TEXTURE_MAP = IntStream.rangeClosed(1, KELP_HEAD_TEXTURE_FRAMES)
            .mapToObj(frame -> FriendsAndFoes.makeID("textures/entity/barnacle/barnacle_kelp_head_" + frame + ".png"))
            .toList();


    public BarnacleKelpHeadFeatureRenderer(RenderLayerParent<BarnacleEntity, BarnacleEntityModel<BarnacleEntity>> featureRendererContext) {
        super(featureRendererContext);
    }


    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, BarnacleEntity barnacle, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float yRot, float xRot) {

        if (barnacle.isInvisible()) {
            return;
        }

        int textureFrame = barnacle.isUnderWater() ? barnacle.tickCount % KELP_HEAD_TEXTURE_FRAMES : 0;

        ResourceLocation kelpTexture = KELP_HEAD_TEXTURE_MAP.get(textureFrame);

        renderColoredCutoutModel(
                this.getParentModel(),
                kelpTexture,
                poseStack,

                bufferSource,

                packedLight,

                barnacle,


                -1

        );
    }
}
