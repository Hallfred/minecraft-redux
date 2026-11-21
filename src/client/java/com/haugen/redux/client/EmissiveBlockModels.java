package com.haugen.redux.client;

import java.util.Set;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.model.SpriteFinder;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

public final class EmissiveBlockModels {
    private static final ResourceLocation OPEN_EYEBLOSSOM_MODEL = id("block/open_eyeblossom");
    private static final Set<ResourceLocation> TEXTURES = Set.of(
            id("block/open_eyeblossom_emissive"));

    public static void register() {
        ModelLoadingPlugin.register(plugin -> plugin.modifyModelAfterBake().register((model, context) -> {
            ResourceLocation resource = context.resourceId();
            if (model == null || resource == null) return model;
            if (OPEN_EYEBLOSSOM_MODEL.equals(resource)) return new EmissiveModel(model);
            return model;
        }));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("minecraft-redux", path);
    }

    private static final class EmissiveModel extends ForwardingBakedModel {
        private EmissiveModel(BakedModel wrapped) {
            this.wrapped = wrapped;
        }

        @Override
        public boolean isVanillaAdapter() {
            return false;
        }

        @Override
        public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos,
                                   Supplier<RandomSource> randomSupplier, RenderContext context) {
            var renderer = RendererAccess.INSTANCE.getRenderer();
            if (renderer == null) {
                wrapped.emitBlockQuads(blockView, state, pos, randomSupplier, context);
                return;
            }
            RenderMaterial material = renderer.materialFinder().emissive(true).disableDiffuse(true)
                    .ambientOcclusion(TriState.FALSE).find();
            SpriteFinder sprites = SpriteFinder.get(
                    Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS));
            context.pushTransform(quad -> {
                if (TEXTURES.contains(sprites.find(quad).contents().name())) quad.material(material);
                return true;
            });
            try {
                wrapped.emitBlockQuads(blockView, state, pos, randomSupplier, context);
            } finally {
                context.popTransform();
            }
        }
    }

    private EmissiveBlockModels() {
    }
}
