package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

@SuppressWarnings("unused")
public class ReduxTags {
    public static class BlockTags {
        public static final TagKey<Block> VULTURES_SPAWNABLE_ON = tag("vultures_spawnable_on");
        public static final TagKey<Block> VULTURE_PERCH_BLOCKS = tag("vulture_perch_blocks");
        public static final TagKey<Block> ALLIGATOR_EGG_LAYABLE_ON = tag("alligator_egg_layable_on");
        public static final TagKey<Block> CRABS_SPAWNABLE_ON = tag("crabs_spawnable_on");
        public static final TagKey<Block> CRAB_BURROW_SPOT_BLOCKS = tag("crab_burrow_spot_blocks");
        public static final TagKey<Block> GLARES_SPAWNABLE_ON = tag("glares_spawnable_on");
        public static final TagKey<Block> MAULERS_SPAWNABLE_ON = tag("maulers_spawnable_on");
        public static final TagKey<Block> COPPER_BUTTONS = tag("copper_buttons");
        public static final TagKey<Block> PENGUINS_SPAWNABLE_ON = tag("penguins_spawnable_on");
        public static final TagKey<Block> BARNACLE_HIDING_SPOT_BLOCKS = tag("barnacle_hiding_spot_blocks");
        public static final TagKey<Block> HEARTH_STONES = tag("hearth_stones");

        private static TagKey<Block> tag(@NotNull String name) {
            return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, name));
        }
    }

    public static class ItemTags {

        public static final TagKey<Item> ALLIGATOR_FOOD_ITEMS = tag("alligator_food_items");
        public static final TagKey<Item> LIZARD_TEMPT_ITEMS = tag("lizard_tempt_items");
        public static final TagKey<Item> SHEARS = tag("shears");
        public static final TagKey<Item> EGGS = tag("eggs");
        public static final TagKey<Item> GLARE_FOOD_ITEMS = tag("glare_food_items");
        public static final TagKey<Item> GLARE_TEMPT_ITEMS = tag("glare_tempt_items");
        public static final TagKey<Item> TOTEMS = tag("totems");
        public static final TagKey<Item> REPAIRS_WILDFIRE_CROWN = tag("repairs_wildfire_crown");
        public static final TagKey<Item> CRAB_TEMPT_ITEMS = tag("crab_tempt_items");
        public static final TagKey<Item> PENGUIN_TEMPT_ITEMS = tag("penguin_tempt_items");

        private static TagKey<Item> tag(String name) {
            return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, name));
        }
    }

    public static class EntityTypes {
        public static final TagKey<EntityType<?>> SAFE_EGG_WALKERS = tag("safe_egg_walkers");
        public static final TagKey<EntityType<?>> VULTURE_HOSTILES = tag("vulture_hostiles");
        public static final TagKey<EntityType<?>> CATFISH_HOSTILES = tag("catfish_hostiles");
        public static final TagKey<EntityType<?>> ALLIGATOR_HOSTILES = tag("alligator_hostiles");
        public static final TagKey<EntityType<?>> MAULER_PREY = tag("mauler_prey");
        public static final TagKey<EntityType<?>> WILDFIRE_ALLIES = tag("wildfire_allies");
        public static final TagKey<EntityType<?>> BARNACLE_AVOID_TARGETS = tag("barnacle_avoid_targets");
        public static final TagKey<EntityType<?>> BARNACLE_PREY = tag("barnacle_prey");

        public static final TagKey<EntityType<?>> REDUX_ENTITIES = tag("naturalist_entities");

        private static @NotNull TagKey<EntityType<?>> tag(String name) {
            return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, name));
        }
    }

    public static class Biomes {
        public static final TagKey<Biome> HAS_ALLIGATOR = tag("has_alligator");
        public static final TagKey<Biome> HAS_BASS = tag("has_bass");
        public static final TagKey<Biome> HAS_CATFISH = tag("has_catfish");
        public static final TagKey<Biome> HAS_LION = tag("has_lion");
        public static final TagKey<Biome> HAS_LIZARD = tag("has_lizard");
        public static final TagKey<Biome> HAS_VULTURE = tag("has_vulture");
        public static final TagKey<Biome> HAS_CRAB = tag("has_crab");

        public static final TagKey<Biome> BLACKLIST_ALLIGATOR = tag("blacklist/blacklist_alligator");
        public static final TagKey<Biome> BLACKLIST_BASS = tag("blacklist/blacklist_bass");
        public static final TagKey<Biome> BLACKLIST_CATFISH = tag("blacklist/blacklist_catfish");
        public static final TagKey<Biome> BLACKLIST_LIZARD = tag("blacklist/blacklist_lizard");
        public static final TagKey<Biome> BLACKLIST_VULTURE = tag("blacklist/blacklist_vulture");
        public static final TagKey<Biome> BLACKLIST_FOREST_FOXES = tag("blacklist/blacklist_forest_foxes");
        public static final TagKey<Biome> BLACKLIST_FOREST_RABBITS = tag("blacklist/blacklist_forest_rabbits");

        public static final TagKey<Biome> HAS_BADLANDS_MAULER = tag("has_badlands_mauler");
        public static final TagKey<Biome> HAS_DESERT_MAULER = tag("has_desert_mauler");
        public static final TagKey<Biome> HAS_GLARE = tag("has_glare");
        public static final TagKey<Biome> HAS_ICEOLOGER = tag("has_iceologer");
        public static final TagKey<Biome> HAS_ILLUSIONER = tag("has_illusioner");
        public static final TagKey<Biome> HAS_RASCAL = tag("has_rascal");
        public static final TagKey<Biome> HAS_SAVANNA_MAULER = tag("has_savanna_mauler");
        public static final TagKey<Biome> HAS_BARNACLE = tag("has_barnacle");
        public static final TagKey<Biome> HAS_PENGUIN = tag("has_penguin");
        public static final TagKey<Biome> HAS_BROWN_BEAR = tag("has_brown_bear");
        public static final TagKey<Biome> HAS_DRENCHED = tag("has_drenched");

        private static @NotNull TagKey<Biome> tag(String name) {
            return TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, name));
        }
    }
}
