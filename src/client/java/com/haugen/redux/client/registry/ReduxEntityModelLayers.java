package com.haugen.redux.client.registry;

import com.haugen.redux.client.entity.model.*;
import com.haugen.redux.client.event.RegisterEntityLayersEvent;
import com.haugen.redux.MinecraftRedux;
import net.minecraft.client.model.IllagerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;

/**
 * @see ModelLayers
 */
public final class ReduxEntityModelLayers {

    public static final ModelLayerLocation BARNACLE_LAYER = new ModelLayerLocation(MinecraftRedux.id("barnacle"), "main");
    public static final ModelLayerLocation CREAKING_LAYER = new ModelLayerLocation(MinecraftRedux.id("creaking"), "main");
    public static final ModelLayerLocation SULFUR_CUBE_LAYER = new ModelLayerLocation(MinecraftRedux.id("sulfur_cube"), "main");
    public static final ModelLayerLocation SULFUR_CUBE_INNER_LAYER = new ModelLayerLocation(MinecraftRedux.id("sulfur_cube"), "inner");
    public static final ModelLayerLocation SMALL_SULFUR_CUBE_LAYER = new ModelLayerLocation(MinecraftRedux.id("small_sulfur_cube"), "main");
    public static final ModelLayerLocation SMALL_SULFUR_CUBE_INNER_LAYER = new ModelLayerLocation(MinecraftRedux.id("small_sulfur_cube"), "inner");
    public static final ModelLayerLocation PENGUIN_LAYER = new ModelLayerLocation(MinecraftRedux.id("penguin"), "main");
    public static final ModelLayerLocation COPPER_GOLEM_LAYER = new ModelLayerLocation(MinecraftRedux.id("copper_golem"), "main");

    public static final ModelLayerLocation CRAB_LAYER = new ModelLayerLocation(MinecraftRedux.id("crab"), "main");
    public static final ModelLayerLocation GLARE_LAYER = new ModelLayerLocation(MinecraftRedux.id("glare"), "main");
    public static final ModelLayerLocation ICEOLOGER_LAYER = new ModelLayerLocation(MinecraftRedux.id("iceologer"), "main");
    public static final ModelLayerLocation ICEOLOGER_ICE_CHUNK_LAYER = new ModelLayerLocation(MinecraftRedux.id("iceologer_ice_chunk"), "main");
    public static final ModelLayerLocation ILLUSIONER_LAYER = new ModelLayerLocation(MinecraftRedux.id("illusioner"), "main");
    public static final ModelLayerLocation MAULER_LAYER = new ModelLayerLocation(MinecraftRedux.id("mauler"), "main");
    public static final ModelLayerLocation RASCAL_LAYER = new ModelLayerLocation(MinecraftRedux.id("rascal"), "main");
    public static final ModelLayerLocation TUFF_GOLEM_LAYER = new ModelLayerLocation(MinecraftRedux.id("tuff_golem"), "main");
    public static final ModelLayerLocation WILDFIRE_CROWN_LAYER = new ModelLayerLocation(MinecraftRedux.id("wildfire_crown"), "main");

    private ReduxEntityModelLayers() {
    }

    public static void registerEntityLayers(RegisterEntityLayersEvent event) {
        event.register(BARNACLE_LAYER, BarnacleEntityModel::getTexturedModelData);
        event.register(CREAKING_LAYER, CreakingModel::createBodyLayer);
        event.register(SULFUR_CUBE_LAYER, SulfurCubeModel::createBodyLayer);
        event.register(SULFUR_CUBE_INNER_LAYER, SulfurCubeModel::createInnerBodyLayer);
        event.register(SMALL_SULFUR_CUBE_LAYER, SmallSulfurCubeModel::createOuterBodyLayer);
        event.register(SMALL_SULFUR_CUBE_INNER_LAYER, SmallSulfurCubeModel::createInnerBodyLayer);
        event.register(PENGUIN_LAYER, PenguinEntityModel::getTexturedModelData);

        event.register(COPPER_GOLEM_LAYER, CopperGolemEntityModel::getTexturedModelData);

        event.register(CRAB_LAYER, CrabEntityModel::getTexturedModelData);

        event.register(GLARE_LAYER, GlareEntityModel::getTexturedModelData);

        event.register(ICEOLOGER_LAYER, IllagerModel::createBodyLayer);
        event.register(ICEOLOGER_ICE_CHUNK_LAYER, IceologerIceChunkModel::getTexturedModelData);
        event.register(ILLUSIONER_LAYER, IllagerModel::createBodyLayer);
        event.register(MAULER_LAYER, MaulerEntityModel::getTexturedModelData);
        event.register(RASCAL_LAYER, RascalEntityModel::getTexturedModelData);
        event.register(TUFF_GOLEM_LAYER, TuffGolemEntityModel::getTexturedModelData);
        event.register(WILDFIRE_CROWN_LAYER, WildfireEntityModel::getTexturedModelData);

    }
}
