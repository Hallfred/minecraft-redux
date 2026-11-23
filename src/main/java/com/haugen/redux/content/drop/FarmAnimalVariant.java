package com.haugen.redux.content.drop;

import com.haugen.redux.MinecraftRedux;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;

public enum FarmAnimalVariant {
    TEMPERATE, WARM, COLD,
    ALBINO("cow/albino"), ASHEN("cow/ashen"), CREAM("cow/cream"), DAIRY("cow/dairy"),
    PINTO("cow/pinto"), SUNSET("cow/sunset"), UMBRA("cow/umbra"),
    AMBER("chicken/amber"), BRONZED("chicken/bronzed"),
    CLUCKSHROOM("chicken/cluckshroom"), DUCK("chicken/duck"), GOLD_CRESTED("chicken/gold_crested"),
    MIDNIGHT("chicken/midnight"), SKEWBALD("chicken/skewbald"), STORMY("chicken/stormy"),
    MOTTLED("pig/mottled"), PIEBALD("pig/piebald"), PINK_FOOTED("pig/pink_footed"),
    SOOTY("pig/sooty"), SPOTTED("pig/spotted"),
    FUZZY("sheep/fuzzy"), INKY("sheep/inky"), LONG_NOSED("sheep/long_nosed"),
    PATCHED("sheep/patched"), ROCKY("sheep/rocky"),
    FROG_BLACK("frog/frog_black"), FROG_BLUE("frog/frog_blue"), FROG_BROWN("frog/frog_brown"),
    FROG_CYAN("frog/frog_cyan"), FROG_GRAY("frog/frog_gray"), FROG_LIGHT_BLUE("frog/frog_light_blue"),
    FROG_LIME("frog/frog_lime"), FROG_MAGENTA("frog/frog_magenta"), FROG_PINK("frog/frog_pink"),
    FROG_PURPLE("frog/frog_purple"), FROG_RED("frog/frog_red"), FROG_WHITE("frog/frog_white"),
    FROG_YELLOW("frog/frog_yellow");

    private static final FarmAnimalVariant[] VARIANTS = values();
    private static final FarmAnimalVariant[] COWS = {ALBINO, ASHEN, CREAM, DAIRY, PINTO, SUNSET, UMBRA};
    private static final FarmAnimalVariant[] CHICKENS = {AMBER, BRONZED, GOLD_CRESTED, MIDNIGHT, SKEWBALD, STORMY};
    private static final FarmAnimalVariant[] RARE_CHICKENS = {CLUCKSHROOM, DUCK};
    private static final FarmAnimalVariant[] PIGS = {MOTTLED, PIEBALD, PINK_FOOTED, SOOTY, SPOTTED};
    private static final FarmAnimalVariant[] SHEEP = {FUZZY, INKY, LONG_NOSED, PATCHED, ROCKY};
    private static final FarmAnimalVariant[] COLD_FROGS = {FROG_BLUE, FROG_CYAN, FROG_LIGHT_BLUE, FROG_WHITE};
    private static final FarmAnimalVariant[] WARM_FROGS = {FROG_LIME, FROG_MAGENTA, FROG_PINK, FROG_RED, FROG_YELLOW};
    private static final FarmAnimalVariant[] TEMPERATE_FROGS = {FROG_BLACK, FROG_BROWN, FROG_GRAY, FROG_PURPLE};

    private final String serializedName = name().toLowerCase(Locale.ROOT);
    private final ResourceLocation texture;
    private final String species;

    FarmAnimalVariant() {
        this.texture = null;
        this.species = null;
    }

    FarmAnimalVariant(String texturePath) {
        this.texture = MinecraftRedux.id("textures/entity/" + texturePath + ".png");
        this.species = texturePath.substring(0, texturePath.indexOf('/'));
    }

    public ResourceLocation texture() {
        return texture;
    }

    public String serializedName() {
        return serializedName;
    }

    public static boolean supports(EntityType<?> type) {
        return type == EntityType.COW || type == EntityType.PIG || type == EntityType.CHICKEN
                || type == EntityType.SHEEP || type == EntityType.FROG;
    }

    public static FarmAnimalVariant of(AgeableMob entity) {
        return ((Carrier) entity).redux$farmVariant();
    }

    public static void set(AgeableMob entity, FarmAnimalVariant variant) {
        boolean matches = variant.species == null || variant.species.equals(EntityType.getKey(entity.getType()).getPath());
        ((Carrier) entity).redux$setFarmVariant(matches ? variant : TEMPERATE);
    }

    public static FarmAnimalVariant fromId(int id) {
        return id >= 0 && id < VARIANTS.length ? VARIANTS[id] : TEMPERATE;
    }

    public static FarmAnimalVariant fromName(String name) {
        for (FarmAnimalVariant variant : VARIANTS) {
            if (variant.serializedName.equals(name)) return variant;
        }
        return TEMPERATE;
    }

    public static FarmAnimalVariant forSpawn(AgeableMob entity, ServerLevelAccessor level) {
        EntityType<?> type = entity.getType();
        Holder<Biome> biome = level.getBiome(entity.blockPosition());
        RandomSource random = level.getRandom();
        if (type == EntityType.FROG) {
            if (random.nextBoolean()) return TEMPERATE;
            if (biome.is(BiomeTags.SPAWNS_COLD_VARIANT_FROGS)) return choose(random, COLD_FROGS);
            if (biome.is(BiomeTags.SPAWNS_WARM_VARIANT_FROGS)) return choose(random, WARM_FROGS);
            return choose(random, TEMPERATE_FROGS);
        }
        if (type == EntityType.SHEEP) return random.nextBoolean() ? TEMPERATE : choose(random, SHEEP);
        if (random.nextBoolean()) {
            float temperature = biome.value().getBaseTemperature();
            if (temperature >= 1) return WARM;
            if (temperature < 0.3F) return COLD;
            return TEMPERATE;
        }
        if (type == EntityType.COW) return choose(random, COWS);
        if (type == EntityType.PIG) return choose(random, PIGS);
        return choose(random, random.nextInt(8) == 0 ? RARE_CHICKENS : CHICKENS);
    }

    private static FarmAnimalVariant choose(RandomSource random, FarmAnimalVariant[] variants) {
        return variants[random.nextInt(variants.length)];
    }

    public interface Carrier {
        FarmAnimalVariant redux$farmVariant();
        void redux$setFarmVariant(FarmAnimalVariant variant);
    }
}
