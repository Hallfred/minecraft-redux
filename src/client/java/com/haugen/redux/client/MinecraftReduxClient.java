package com.haugen.redux.client;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.client.content.spear.SpearRendering;
import com.haugen.redux.client.content.DyeRendering;
import com.haugen.redux.client.entity.base.BaseEndermanEntityRenderer;
import com.haugen.redux.client.entity.nautilus.NautilusRendering;
import com.haugen.redux.client.entity.renderer.BrownBearRenderer;
import com.haugen.redux.client.entity.renderer.DrenchedRenderer;
import com.haugen.redux.client.entity.renderer.HerobrineRenderer;
import com.haugen.redux.client.entity.renderer.ReduxEndermanRenderer;
import com.haugen.redux.client.entity.renderer.ReduxSquidRenderer;
import com.haugen.redux.client.entity.variant.FarmAnimalRendering;
import com.haugen.redux.client.event.RegisterParticlesEvent;
import com.haugen.redux.client.event.RegisterEntityLayersEvent;
import com.haugen.redux.client.event.RegisterEntityRenderersEvent;
import com.haugen.redux.client.particle.FreezingTotemParticle;
import com.haugen.redux.client.particle.IllusionTotemParticle;
import com.haugen.redux.client.particle.GeyserParticles;
import com.haugen.redux.client.util.TotemEffects;
import com.haugen.redux.content.drop.DropBlocks;
import com.haugen.redux.content.plant.ReduxPlants;
import com.haugen.redux.content.drop.DropMobs;
import com.haugen.redux.content.wood.TreeContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationLoader;
import com.haugen.redux.network.packet.TotemEffectPacket;
import com.haugen.redux.registry.ReduxBlocks;
import com.haugen.redux.registry.ReduxEntities;
import com.haugen.redux.registry.ReduxItems;
import com.haugen.redux.registry.ReduxParticleTypes;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MinecraftReduxClient implements ClientModInitializer {
    public static void init() {
        TotemEffectPacket.registerClientHandler(TotemEffects::handle);
        RegisterParticlesEvent.EVENT.addListener(event -> {
            event.register(ReduxParticleTypes.TOTEM_OF_FREEZING.get(), FreezingTotemParticle.Factory::new);
            event.register(ReduxParticleTypes.TOTEM_OF_ILLUSION.get(), IllusionTotemParticle.Factory::new);
            event.register(ReduxParticleTypes.GEYSER.get(), sprites -> new GeyserParticles.EruptionProvider());
            event.register(ReduxParticleTypes.GEYSER_PLUME.get(), GeyserParticles.PlumeProvider::new);
            event.register(ReduxParticleTypes.GEYSER_BASE.get(), GeyserParticles.BaseProvider::new);
            event.register(ReduxParticleTypes.GEYSER_POOF.get(), GeyserParticles.BaseProvider::new);
        });

    }

    @Override
    public void onInitializeClient() {
        ItemProperties.register(ReduxItems.PADDED_SHIELD.get(), ResourceLocation.withDefaultNamespace("blocking"),
                (stack, level, holder, seed) ->
                        holder != null && holder.isUsingItem() && holder.getUseItem() == stack ? 1.0F : 0.0F);
        ItemProperties.register(ReduxItems.DEPTHMETER.get(), MinecraftRedux.id("depth"),
                (stack, level, holder, seed) -> {
                    if (holder == null || holder.level().dimension() != Level.OVERWORLD) return 0.0F;
                    int height = holder.getBlockY();
                    if (height >= 112) return 0.2F;
                    if (height >= 56) return 0.4F;
                    if (height >= 0) return 0.6F;
                    if (height >= -32) return 0.8F;
                    return 1.0F;
                });
        EmissiveBlockModels.register();
        DyeRendering.register();
        init();
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            AnimationLoader.CLIENT.clear();
            com.haugen.redux.client.entity.animation.animator.KeyframeAnimator.clearBindings();
        });
        com.haugen.redux.client.atmosphere.AtmosphereRendering.register();
        ThemedBiomeEffects.register();
        for (var set : WoodContent.sets()) {
            BlockRenderLayerMap.INSTANCE.putBlock(set.tree().leaves, RenderType.cutoutMipped());
            BlockRenderLayerMap.INSTANCE.putBlock(set.tree().sapling, RenderType.cutout());
            var pot = set.tree().parts.get(TreeContent.Part.POTTED_SAPLING);
            if (pot != null) BlockRenderLayerMap.INSTANCE.putBlock(pot, RenderType.cutout());
        }
        BlockRenderLayerMap.INSTANCE.putBlock(ReduxPlants.CATTAIL, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(com.haugen.redux.content.biome.ThemedBlocks.SCARLET_CORAL, RenderType.cutout());
        DropBlocks.CROSS_MODELS.forEach(block -> BlockRenderLayerMap.INSTANCE.putBlock(block, RenderType.cutout()));
        BlockRenderLayerMap.INSTANCE.putBlock(DropBlocks.SULFUR_SPIKE, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(DropBlocks.PALE_MOSS_CARPET, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(DropBlocks.STRAW_BED, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(DropBlocks.WILDFLOWERS, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(DropBlocks.RESIN_CLUMP, RenderType.cutout());
        DropBlocks.POPLAR_FOLIAGE.keySet().forEach(leaf ->
                BlockRenderLayerMap.INSTANCE.putBlock(leaf, RenderType.cutoutMipped()));
        ColorProviderRegistry.BLOCK.register((state, level, pos, tint) -> level == null || pos == null
                ? GrassColor.getDefaultColor() : BiomeColors.getAverageGrassColor(level, pos),
                DropBlocks.WILDFLOWERS, DropBlocks.BUSH);
        ColorProviderRegistry.ITEM.register((stack, tint) -> tint == 0 ? GrassColor.getDefaultColor() : -1,
                DropBlocks.BUSH.asItem());
        net.minecraft.core.registries.BuiltInRegistries.BLOCK.stream().filter(block -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("minecraft-redux") && block instanceof net.minecraft.world.level.block.FlowerPotBlock).forEach(block -> BlockRenderLayerMap.INSTANCE.putBlock(block, RenderType.cutout()));
        ColorProviderRegistry.BLOCK.register((state, level, pos, tint) -> level != null && pos != null
                ? BiomeColors.getAverageGrassColor(level, pos) : GrassColor.getDefaultColor(), ReduxPlants.CATTAIL);
        ColorProviderRegistry.ITEM.register((stack, tint) -> tint == 0 ? GrassColor.getDefaultColor() : -1, ReduxPlants.CATTAIL.asItem());

        com.haugen.redux.client.registry.ReduxEntityRenderers.registerEntityRenderers(
                new RegisterEntityRenderersEvent(EntityRendererRegistry::register));
        com.haugen.redux.client.registry.ReduxEntityModelLayers.registerEntityLayers(
                new RegisterEntityLayersEvent((type, supplier) ->
                        EntityModelLayerRegistry.registerModelLayer(type, supplier::get)));
        com.haugen.redux.client.entity.DropMobRendering.register();
        FarmAnimalRendering.register();
        EntityRendererRegistry.register(ReduxEntities.BASS, com.haugen.redux.client.entity.renderer.BassRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.BROWN_BEAR, BrownBearRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.DRENCHED, DrenchedRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.CATFISH, com.haugen.redux.client.entity.renderer.CatfishRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.LIZARD, com.haugen.redux.client.entity.renderer.LizardRenderer::new);
        EntityRendererRegistry.register(ReduxEntities.HEROBRINE, HerobrineRenderer::new);
        for (var set : WoodContent.sets()) {
            set.shapes().forEach((shape, block) -> {
                if (shape.cutout) {
                    BlockRenderLayerMap.INSTANCE.putBlock(block, RenderType.cutout());
                }
            });
        }
        ReduxSquidRenderer.register();
        BlockRenderLayerMap.INSTANCE.putBlock(DropBlocks.GOLDEN_GRASS, RenderType.cutout());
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
        EntityRendererRegistry.register(EntityType.ENDERMAN,
                ReduxEndermanRenderer::new);
    }
}
