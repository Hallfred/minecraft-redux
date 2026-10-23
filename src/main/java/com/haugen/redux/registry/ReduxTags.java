package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

public class ReduxTags {

    public static class Items {

        public static final TagKey<Item> SUCCULENTS = createTag("succulents");
        public static final TagKey<Item> OLIVES = createTag("olives");

        private static TagKey<Item> createTag(String name) {
            return TagKey.create(Registries.ITEM, MinecraftRedux.id(name));
        }
    }

    public static class EntityTypes {

        public static final TagKey<EntityType<?>> CANT_SUCCULENT_SLOWED = createTag("cant_succulent_slowed");

        private static TagKey<EntityType<?>> createTag(String name) {
            return TagKey.create(Registries.ENTITY_TYPE, MinecraftRedux.id(name));
        }
    }

    public static class Biomes {

        private static TagKey<Biome> createTag(String name) {
            return TagKey.create(Registries.BIOME, MinecraftRedux.id(name));
        }
    }

    public static class Blocks {

        public static final TagKey<Block> SUCCULENTS = createTag("succulents");
        public static final TagKey<Block> SUCCULENT_VERTICAL_PLACEMENT_OVERRIDE = createTag("succulent_vertical_placement_override");
        public static final TagKey<Block> SUCCULENT_HORIZONTAL_PLACEMENT_OVERRIDE = createTag("succulent_horizontal_placement_override");

        private static TagKey<Block> createTag(String name) {
            return TagKey.create(Registries.BLOCK, MinecraftRedux.id(name));
        }
    }
}