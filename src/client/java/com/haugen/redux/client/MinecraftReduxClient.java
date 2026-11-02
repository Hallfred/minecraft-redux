package com.haugen.redux.client;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.client.content.mobs.MobsRendering;
import com.haugen.redux.client.content.spear.SpearRendering;
import com.haugen.redux.client.entity.base.BaseCreeperRenderer;
import com.haugen.redux.client.entity.base.BaseEndermanEntityRenderer;
import com.haugen.redux.client.entity.renderer.ReduxEndermanRenderer;
import net.minecraft.world.entity.EntityType;
import com.haugen.redux.client.entity.nautilus.NautilusRendering;
import com.haugen.redux.client.entity.renderer.HerobrineRenderer;
import com.haugen.redux.client.entity.renderer.ReduxSquidRenderer;
import com.haugen.redux.client.event.RegisterEntityLayersEvent;
import com.haugen.redux.client.event.RegisterEntityRenderersEvent;
import com.haugen.redux.client.event.RegisterParticlesEvent;
import com.haugen.redux.client.particle.FreezingTotemParticle;
import com.haugen.redux.client.particle.IllusionTotemParticle;
import com.haugen.redux.client.registry.ReduxEntityModelLayers;
import com.haugen.redux.client.registry.ReduxEntityRenderers;
import com.haugen.redux.client.util.TotemEffects;
import com.haugen.redux.content.plant.ReduxPlants;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.content.wood.WoodSet;
import com.haugen.redux.network.packet.TotemEffectPacket;
import com.haugen.redux.registry.ReduxParticleTypes;
import com.haugen.redux.registry.ReduxBlocks;
import com.haugen.redux.registry.ReduxEntities;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.level.GrassColor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MinecraftReduxClient implements ClientModInitializer {
    public static void init() {
        TotemEffectPacket.registerClientHandler(TotemEffects::handle);
        RegisterParticlesEvent.EVENT.addListener(event -> {
            event.register(ReduxParticleTypes.TOTEM_OF_FREEZING.get(), FreezingTotemParticle.Factory::new);
            event.register(ReduxParticleTypes.TOTEM_OF_ILLUSION.get(), IllusionTotemParticle.Factory::new);
        });
        RegisterEntityRenderersEvent.EVENT.addListener(ReduxEntityRenderers::registerEntityRenderers);

        RegisterEntityLayersEvent.EVENT.addListener(ReduxEntityModelLayers::registerEntityLayers);
    }

    @Override
    public void onInitializeClient() {
        com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader.registerClientThread();
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader.CLIENT.clear();
            com.haugen.redux.client.entity.animation.animator.KeyframeAnimator.clearBindings();
        });
        FoodHud.register();
        var atmosphere = com.haugen.redux.client.atmosphere.AtmosphereConfig.INSTANCE;
        MinecraftRedux.LOGGER.info("Redux atmosphere loaded (enabled={})", atmosphere.enabled);
        ThemedBiomeEffects.register();
        for (var set : java.util.List.of(com.haugen.redux.content.wood.WoodContent.CYPRESS)) {
            BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutoutMipped(), set.leaves);
            BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), set.sapling, set.pottedSapling);
        }
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), com.haugen.redux.content.plant.BiomePlants.CATTAIL, com.haugen.redux.content.plant.BiomePlants.GOLDEN_GRASS, com.haugen.redux.content.plant.BiomePlants.LAVENDER);
        net.minecraft.core.registries.BuiltInRegistries.BLOCK.stream().filter(block -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("minecraft-redux") && block instanceof net.minecraft.world.level.block.FlowerPotBlock).forEach(block -> BlockRenderLayerMap.INSTANCE.putBlock(block, RenderType.cutout()));
        ColorProviderRegistry.BLOCK.register((state, level, pos, tint) -> level != null && pos != null
                ? BiomeColors.getAverageGrassColor(level, pos) : GrassColor.getDefaultColor(), com.haugen.redux.content.plant.BiomePlants.CATTAIL);
        ColorProviderRegistry.ITEM.register((stack, tint) -> tint == 0 ? GrassColor.getDefaultColor() : -1, com.haugen.redux.content.plant.BiomePlants.CATTAIL.asItem());

        MobsRendering.register();
        EntityRendererRegistry.register(ReduxEntities.BASS, com.haugen.redux.client.entity.renderer.BassRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.CATFISH, com.haugen.redux.client.entity.renderer.CatfishRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.LIZARD, com.haugen.redux.client.entity.renderer.LizardRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.VULTURE, com.haugen.redux.client.entity.renderer.VultureRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.HEROBRINE, HerobrineRenderer::new);
        BlockRenderLayerMap.INSTANCE.putBlock(ReduxBlocks.PALM_LEAVES, RenderType.cutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlock(ReduxBlocks.PALM_SAPLING, RenderType.cutout());
        for (var set : WoodContent.sets()) {
            set.shapes().forEach((shape, block) -> {
                if (shape == WoodSet.Shape.DOOR || shape == WoodSet.Shape.TRAPDOOR) {
                    BlockRenderLayerMap.INSTANCE.putBlock(block, RenderType.cutout());
                }
            });
        }
        ReduxSquidRenderer.register();
        for (var block : java.util.List.of(ReduxBlocks.COCONUT_CROP,
                ReduxPlants.GOLDEN_GRASS,
                ReduxPlants.PRICKLY_PEAR,
                ReduxPlants.GRAPEVINE
        )) {
            BlockRenderLayerMap.INSTANCE.putBlock(block, RenderType.cutout());
        }
        ColorProviderRegistry.BLOCK.register(
                (state, world, pos, index) -> 0x5C8F40, ReduxPlants.GRAPEVINE);
        SpearRendering.register();
        com.haugen.redux.client.content.steel.SteelRendering.register();
        BlockRenderLayerMap.INSTANCE.putBlock(ReduxBlocks.DRIED_GHAST, RenderType.cutout());
        NautilusRendering.register();
        EntityRendererRegistry.register(ReduxEntities.ALLIGATOR,
                context -> new GeoEntityRenderer<>(
                        context, new DefaultedEntityGeoModel<>(MinecraftRedux.id("alligator"))));

        EntityRendererRegistry.register(ReduxEntities.END_ENDERMAN,
                context -> new BaseEndermanEntityRenderer<>(
                        context, ReduxEntities.END_ENDERMAN, MinecraftRedux.id("end_enderman"), false));
        EntityRendererRegistry.register(ReduxEntities.END_ISLANDS_ENDERMAN,
                context -> new BaseEndermanEntityRenderer<>(
                        context, ReduxEntities.END_ISLANDS_ENDERMAN, MinecraftRedux.id("end_islands_enderman")));
        EntityRendererRegistry.register(ReduxEntities.ENDER_BULLET,
                context -> new GeoEntityRenderer<>(context, new DefaultedEntityGeoModel<>(MinecraftRedux.id("ender_bullet"))));
        EntityRendererRegistry.register(EntityType.ENDERMAN,
                ReduxEndermanRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.OCEAN_CREEPER,
                BaseCreeperRenderer::new);
    }
}
