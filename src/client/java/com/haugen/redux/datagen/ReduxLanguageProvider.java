package com.haugen.redux.datagen;

import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.registry.ReduxBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;

import java.util.concurrent.CompletableFuture;

public class ReduxLanguageProvider extends FabricLanguageProvider {
    // For newer Fabric versions, add HolderLookup.Provider to the constructor
    public ReduxLanguageProvider(FabricDataOutput dataOutput, CompletableFuture<HolderLookup.Provider> registryLookup) {
        super(dataOutput, registryLookup);
    }

    @Override
    public void generateTranslations(HolderLookup.Provider registryLookup, TranslationBuilder translationBuilder) {
        translationBuilder.add("commands.minecraft-redux.locate.searching", "Searching for %s...");
        translationBuilder.add("commands.minecraft-redux.locate.stopped", "Search for %s stopped. Try searching from a different location.");
        translationBuilder.add("item.minecraft-redux.steel_ingot", "Steel Ingot");
        translationBuilder.add("item.minecraft-redux.steel_nugget", "Steel Nugget");
        translationBuilder.add("item.minecraft-redux.steel_mattock", "Steel Mattock");
        translationBuilder.add("item.minecraft-redux.compound_bow", "Compound Bow");
        translationBuilder.add("item.minecraft.shears", "Steel Shears");
        translationBuilder.add("entity.minecraft-redux.end_enderman", "End Enderman");
        translationBuilder.add("entity.minecraft-redux.end_islands_enderman", "End Islands Enderman");
        translationBuilder.add("entity.minecraft-redux.ender_bullet", "Ender Bullet");
        translationBuilder.add("item.minecraft-redux.end_enderman_spawn_egg", "End Enderman Spawn Egg");
        translationBuilder.add("item.minecraft-redux.end_islands_enderman_spawn_egg", "End Islands Enderman Spawn Egg");
        ReduxMobTranslations.addTranslations(translationBuilder);
        WildlifeTranslations.addTranslations(translationBuilder);
        translationBuilder.add("message.minecraft-redux.surface_safe", "Evil has been banished from the surface.");
        translationBuilder.add("entity.minecraft-redux.herobrine", "Herobrine");
        translationBuilder.add("entity.minecraft-redux.alligator", "Alligator");
        translationBuilder.add("item.minecraft-redux.alligator_spawn_egg", "Alligator Spawn Egg");
        translationBuilder.add("effect.minecraft-redux.breath_of_the_nautilus", "Breath of the Nautilus");
        translationBuilder.add("entity.minecraft-redux.nautilus", "Nautilus");
        translationBuilder.add("item.minecraft-redux.nautilus_spawn_egg", "Nautilus Spawn Egg");
        translationBuilder.add("subtitles.minecraft-redux.entity.baby_nautilus.ambient", "Baby Nautilus chitters");
        translationBuilder.add("subtitles.minecraft-redux.entity.baby_nautilus.ambient_land", "Baby Nautilus chitters");
        translationBuilder.add("subtitles.minecraft-redux.entity.baby_nautilus.death", "Baby Nautilus dies");
        translationBuilder.add("subtitles.minecraft-redux.entity.baby_nautilus.death_land", "Baby Nautilus dies");
        translationBuilder.add("subtitles.minecraft-redux.entity.baby_nautilus.eat", "Baby Nautilus eats");
        translationBuilder.add("subtitles.minecraft-redux.entity.baby_nautilus.hurt", "Baby Nautilus hurts");
        translationBuilder.add("subtitles.minecraft-redux.entity.baby_nautilus.hurt_land", "Baby Nautilus hurts");
        translationBuilder.add("subtitles.minecraft-redux.entity.baby_nautilus.swim", "Baby Nautilus swims");
        translationBuilder.add("subtitles.minecraft-redux.entity.nautilus.ambient", "Nautilus clacks");
        translationBuilder.add("subtitles.minecraft-redux.entity.nautilus.ambient_land", "Nautilus clacks");
        translationBuilder.add("subtitles.minecraft-redux.entity.nautilus.dash", "Nautilus jets");
        translationBuilder.add("subtitles.minecraft-redux.entity.nautilus.dash_land", "Nautilus jets");
        translationBuilder.add("subtitles.minecraft-redux.entity.nautilus.dash_ready", "Nautilus recovers");
        translationBuilder.add("subtitles.minecraft-redux.entity.nautilus.dash_ready_land", "Nautilus recovers");
        translationBuilder.add("subtitles.minecraft-redux.entity.nautilus.death", "Nautilus dies");
        translationBuilder.add("subtitles.minecraft-redux.entity.nautilus.death_land", "Nautilus dies");
        translationBuilder.add("subtitles.minecraft-redux.entity.nautilus.eat", "Nautilus eats");
        translationBuilder.add("subtitles.minecraft-redux.entity.nautilus.hurt", "Nautilus hurts");
        translationBuilder.add("subtitles.minecraft-redux.entity.nautilus.hurt_land", "Nautilus hurts");
        translationBuilder.add("subtitles.minecraft-redux.entity.nautilus.swim", "Nautilus swims");
        translationBuilder.add("subtitles.minecraft-redux.item.nautilus_saddle_equip", "Saddle equips");
        translationBuilder.add("subtitles.minecraft-redux.item.nautilus_saddle_underwater_equip", "Saddle equips");
        translationBuilder.add("tag.item.minecraft-redux.nautilus_food", "Nautilus Food");
        translationBuilder.add("tag.item.minecraft-redux.nautilus_bucket_food", "Nautilus Fish Buckets");
        translationBuilder.add("tag.item.minecraft-redux.nautilus_taming_items", "Nautilus Taming Food");
        translationBuilder.add("entity.minecraft-redux.zombie_nautilus", "Zombie Nautilus");
        translationBuilder.add("item.minecraft-redux.zombie_nautilus_spawn_egg", "Zombie Nautilus Spawn Egg");
        translationBuilder.add("subtitles.minecraft-redux.entity.zombie_nautilus.ambient", "Zombie Nautilus clacks");
        translationBuilder.add("subtitles.minecraft-redux.entity.zombie_nautilus.ambient_land", "Zombie Nautilus clacks");
        translationBuilder.add("subtitles.minecraft-redux.entity.zombie_nautilus.dash", "Zombie Nautilus jets");
        translationBuilder.add("subtitles.minecraft-redux.entity.zombie_nautilus.dash_land", "Zombie Nautilus jets");
        translationBuilder.add("subtitles.minecraft-redux.entity.zombie_nautilus.dash_ready", "Zombie Nautilus recovers");
        translationBuilder.add("subtitles.minecraft-redux.entity.zombie_nautilus.dash_ready_land", "Zombie Nautilus recovers");
        translationBuilder.add("subtitles.minecraft-redux.entity.zombie_nautilus.death", "Zombie Nautilus dies");
        translationBuilder.add("subtitles.minecraft-redux.entity.zombie_nautilus.death_land", "Zombie Nautilus dies");
        translationBuilder.add("subtitles.minecraft-redux.entity.zombie_nautilus.eat", "Zombie Nautilus eats");
        translationBuilder.add("subtitles.minecraft-redux.entity.zombie_nautilus.hurt", "Zombie Nautilus hurts");
        translationBuilder.add("subtitles.minecraft-redux.entity.zombie_nautilus.hurt_land", "Zombie Nautilus hurts");
        translationBuilder.add("subtitles.minecraft-redux.entity.zombie_nautilus.swim", "Zombie Nautilus swims");
        translationBuilder.add("block.minecraft-redux.dried_ghast", "Dried Ghast");
        translationBuilder.add("enchantment.minecraft-redux.lunge", "Lunge");
        translationBuilder.add("item.minecraft-redux.diamond_spear", "Diamond Spear");
        translationBuilder.add("item.minecraft-redux.golden_spear", "Golden Spear");
        translationBuilder.add("item.minecraft-redux.iron_spear", "Iron Spear");
        translationBuilder.add("item.minecraft-redux.netherite_spear", "Netherite Spear");
        translationBuilder.add("item.minecraft-redux.stone_spear", "Stone Spear");
        translationBuilder.add("item.minecraft-redux.wooden_spear", "Wooden Spear");
        translationBuilder.add("subtitles.minecraft-redux.item.spear.attack", "Spear jabs");
        translationBuilder.add("subtitles.minecraft-redux.item.spear.hit", "Spear hits");
        translationBuilder.add("subtitles.minecraft-redux.item.spear.lunge", "Spear lunges");
        translationBuilder.add("subtitles.minecraft-redux.item.spear.use", "Charges with Spear");
        translationBuilder.add("subtitles.minecraft-redux.item.spear_wood.attack", "Spear jabs");
        translationBuilder.add("subtitles.minecraft-redux.item.spear_wood.hit", "Spear hits");
        translationBuilder.add("subtitles.minecraft-redux.item.spear_wood.use", "Charges with Spear");
        translationBuilder.add("tag.item.minecraft-redux.spears", "Spears");
        translationBuilder.add("entity.minecraft-redux.ocean_creeper", "Ocean Creeper");
        translationBuilder.add("item.minecraft-redux.ocean_creeper_spawn_egg", "Ocean Creeper Spawn Egg");
        translationBuilder.add("subtitles.minecraft-redux.entity.ocean_creeper.death", "Ocean Creeper dies");
        translationBuilder.add("subtitles.minecraft-redux.entity.ocean_creeper.hurt", "Ocean Creeper hurts");
        translationBuilder.add("subtitles.minecraft-redux.entity.ocean_creeper.hurt_inflated", "Ocean Creeper hurts");
        translationBuilder.add("subtitles.minecraft-redux.entity.ocean_creeper.inflate", "Ocean Creeper inflates");
        translationBuilder.add("subtitles.minecraft-redux.entity.ocean_creeper.deflate", "Ocean Creeper deflates");
        translationBuilder.add(ReduxBlocks.COCONUT_CROP, "Coconut");
        translationBuilder.add(com.haugen.redux.content.plant.ReduxPlants.GOLDEN_GRASS, "Golden Grass");
        translationBuilder.add(com.haugen.redux.content.plant.ReduxPlants.PRICKLY_PEAR, "Prickly Pear Cactus");
        translationBuilder.add(com.haugen.redux.content.plant.ReduxPlants.GRAPEVINE, "Grapevine");
        translationBuilder.add(com.haugen.redux.content.plant.ReduxPlants.GRAPES, "Grapes");
        translationBuilder.add(com.haugen.redux.content.plant.ReduxPlants.GRAPE_SEEDS, "Grape Seeds");
        translationBuilder.add(com.haugen.redux.content.plant.ReduxPlants.PRICKLY_PEAR_FRUIT, "Prickly Pear");
        for (var set : WoodContent.sets()) {
            translationBuilder.add(set.planks(), set.displayName() + " Planks");
            translationBuilder.add(set.log(), set.displayName() + " Log");
            set.shapes().forEach((shape, block) -> translationBuilder.add(block, set.displayName() + " " + shape.displayName));
        }
        for (var set : StoneContent.sets()) {
            translationBuilder.add(set.base(), set.displayName());
            translationBuilder.add(set.stairs(), set.displayName() + " Stairs");
            translationBuilder.add(set.slab(), set.displayName() + " Slab");
            translationBuilder.add(set.wall(), set.displayName() + " Wall");
        }
        translationBuilder.add(ReduxBlocks.PALM_LEAVES, "Palm Leaves");
        translationBuilder.add(ReduxBlocks.PALM_SAPLING, "Palm Sapling");
    }
}
