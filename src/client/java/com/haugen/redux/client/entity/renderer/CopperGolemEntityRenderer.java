package com.haugen.redux.client.entity.renderer;

import com.google.common.collect.ImmutableMap;
import com.haugen.redux.client.entity.model.CopperGolemEntityModel;
import com.haugen.redux.client.registry.FriendsAndFoesEntityModelLayers;
import com.haugen.redux.content.mobs.FriendsAndFoes;
import com.haugen.redux.entity.CopperGolemEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.WeatheringCopper;

import java.util.Map;

@SuppressWarnings({"rawtypes", "unchecked"})

public final class CopperGolemEntityRenderer extends MobRenderer<CopperGolemEntity, CopperGolemEntityModel<CopperGolemEntity>> {
    private static final Map<WeatheringCopper.WeatherState, ResourceLocation> OXIDATION_TO_TEXTURE_MAP = ImmutableMap.of(
            WeatheringCopper.WeatherState.UNAFFECTED, FriendsAndFoes.makeID("textures/entity/copper_golem/copper_golem.png"),
            WeatheringCopper.WeatherState.EXPOSED, FriendsAndFoes.makeID("textures/entity/copper_golem/exposed_copper_golem.png"),
            WeatheringCopper.WeatherState.WEATHERED, FriendsAndFoes.makeID("textures/entity/copper_golem/weathered_copper_golem.png"),
            WeatheringCopper.WeatherState.OXIDIZED, FriendsAndFoes.makeID("textures/entity/copper_golem/oxidized_copper_golem.png")
    );

    public CopperGolemEntityRenderer(EntityRendererProvider.Context context) {
        super(
                context,
                new CopperGolemEntityModel(context.bakeLayer(FriendsAndFoesEntityModelLayers.COPPER_GOLEM_LAYER)),
                0.35f
        );
    }

    @Override

    public ResourceLocation getTextureLocation(CopperGolemEntity copperGolem) {

        return OXIDATION_TO_TEXTURE_MAP.get(copperGolem.getOxidationLevel());
    }
}
