package com.haugen.redux.entity;

import com.haugen.redux.content.ocean.OceanCreeperContent;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.base.CreeperType;
import com.haugen.redux.entity.custom.PufferfishCreeper;


import java.util.Locale;

public class OceanCreeper {

    public static final CreeperType OCEAN = new CreeperType.Builder()
            .setTexture(creeper -> {
                if (creeper instanceof PufferfishCreeper pufferfish) {
                    int id = pufferfish.getPuffId();
                    PufferfishCreeper.Variant variant = pufferfish.getVariant();
                    return MinecraftRedux.id("textures/entity/ocean_creeper/" + variant.name().toLowerCase(Locale.ROOT) + "_" + id + ".png");
                }
                return MinecraftRedux.id("textures/entity/ocean_creeper/brown_1.png");
            })
            .setGlowingTexture(MinecraftRedux.id("textures/entity/ocean_creeper/glow.png"))
            .setChargedTexture(MinecraftRedux.id("textures/entity/armor/creeper_armor_4.png"))
            .setModel(creeper -> {
                if (creeper instanceof PufferfishCreeper pufferfish) {
                    int id = pufferfish.getPuffId();
                    return MinecraftRedux.id("geo/entity/ocean_" + id + ".geo.json");
                }
                return MinecraftRedux.id("geo/entity/ocean_1.geo.json");
            })
            .setAnimation(MinecraftRedux.id("animations/entity/ocean.animation.json"))
            .addAttributes(builder -> {
                builder.add(Attributes.MAX_HEALTH, 16);
                builder.add(Attributes.MOVEMENT_SPEED, 1.7);
                builder.add(Attributes.ENTITY_INTERACTION_RANGE, 2.5);
            })
            .setDeathSounds(OceanCreeperContent.OCEAN_DEATH)
            .setHurtSound(creeper -> {
                if (creeper instanceof PufferfishCreeper fish && fish.getPuffId() == 3) {
                    return OceanCreeperContent.OCEAN_HURT_INFLATED.get();
                }
                return OceanCreeperContent.OCEAN_HURT_DEFLATED.get();
            })
            .setFlopSounds(() -> SoundEvents.PUFFER_FISH_FLOP)
            .setMelee(20)
            .build();
}
