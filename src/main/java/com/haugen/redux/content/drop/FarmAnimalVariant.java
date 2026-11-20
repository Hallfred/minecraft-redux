package com.haugen.redux.content.drop;

import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;

public enum FarmAnimalVariant {
    TEMPERATE, WARM, COLD;

    private static final FarmAnimalVariant[] VARIANTS = values();

    public static boolean supports(EntityType<?> type) {
        return type == EntityType.COW || type == EntityType.PIG || type == EntityType.CHICKEN;
    }

    public static FarmAnimalVariant of(LivingEntity entity) {
        return entity instanceof Carrier carrier && supports(entity.getType()) ? carrier.redux$farmVariant() : TEMPERATE;
    }

    public static void set(AgeableMob mob, FarmAnimalVariant variant) {
        if (supports(mob.getType())) ((Carrier) mob).redux$setFarmVariant(variant);
    }

    public static FarmAnimalVariant fromId(int id) {
        return id >= 0 && id < VARIANTS.length ? VARIANTS[id] : TEMPERATE;
    }

    public static FarmAnimalVariant forBiome(Biome biome) {
        float temperature = biome.getBaseTemperature();
        if (temperature >= 1) return WARM;
        if (temperature < 0.3F) return COLD;
        return TEMPERATE;
    }

    public Item egg() {
        return switch (this) {
            case TEMPERATE -> Items.EGG;
            case WARM -> DropMobs.BROWN_EGG;
            case COLD -> DropMobs.BLUE_EGG;
        };
    }

    public interface Carrier {
        FarmAnimalVariant redux$farmVariant();
        void redux$setFarmVariant(FarmAnimalVariant variant);
    }
}
