package com.haugen.redux.datagen;

import com.haugen.redux.content.blackbronze.BlackBronzeContent;
import com.haugen.redux.content.titanium.TitaniumContent;
import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.content.dye.DyeContent;
import com.haugen.redux.content.wood.WoodContent;
import com.haugen.redux.registry.ReduxBlocks;
import com.haugen.redux.registry.ReduxItems;
import java.util.concurrent.CompletableFuture;
import java.util.Locale;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;

public class ReduxLanguageProvider extends FabricLanguageProvider {
    // For newer Fabric versions, add HolderLookup.Provider to the constructor
    public ReduxLanguageProvider(FabricDataOutput dataOutput, CompletableFuture<HolderLookup.Provider> registryLookup) {
        super(dataOutput, registryLookup);
    }

    @Override
    public void generateTranslations(HolderLookup.Provider registryLookup, TranslationBuilder translationBuilder) {
        for (var set : DyeContent.sets()) {
            String color = set.name().substring(0, 1).toUpperCase(Locale.ROOT) + set.name().substring(1);
            translationBuilder.add(set.dye(), color + " Dye");
            translationBuilder.add(set.wool(), color + " Wool");
            translationBuilder.add(set.carpet(), color + " Carpet");
            translationBuilder.add(set.terracotta(), color + " Terracotta");
            translationBuilder.add(set.glazedTerracotta(), color + " Glazed Terracotta");
            translationBuilder.add(set.glass(), color + " Stained Glass");
            translationBuilder.add(set.pane(), color + " Stained Glass Pane");
            translationBuilder.add(set.candle(), color + " Candle");
            translationBuilder.add(set.candleCake(), "Cake with " + color + " Candle");
            translationBuilder.add(set.box(), color + " Shulker Box");
            translationBuilder.add(set.bed(), color + " Bed");
        }
        translationBuilder.add("commands.minecraft-redux.locate.searching", "Searching for %s...");
        translationBuilder.add("commands.minecraft-redux.locate.stopped", "Search for %s stopped. Try searching from a different location.");
        translationBuilder.add("biome.minecraft-redux.ancient_dead_coral_reef", "Ancient Dead Coral Reef");
        translationBuilder.add("item.minecraft-redux.steel_ingot", "Steel Ingot");
        translationBuilder.add(BlackBronzeContent.INGOT, "Black Bronze Ingot");
        translationBuilder.add(BlackBronzeContent.SWORD, "Black Bronze Sword");
        translationBuilder.add(BlackBronzeContent.PICKAXE, "Black Bronze Pickaxe");
        translationBuilder.add(BlackBronzeContent.AXE, "Black Bronze Axe");
        translationBuilder.add(BlackBronzeContent.SHOVEL, "Black Bronze Shovel");
        translationBuilder.add(BlackBronzeContent.HOE, "Black Bronze Hoe");
        translationBuilder.add(TitaniumContent.RAW, "Raw Titanium");
        translationBuilder.add(TitaniumContent.INGOT, "Titanium Ingot");
        translationBuilder.add(TitaniumContent.SWORD, "Titanium Sword");
        translationBuilder.add(TitaniumContent.PICKAXE, "Titanium Pickaxe");
        translationBuilder.add(TitaniumContent.AXE, "Titanium Axe");
        translationBuilder.add(TitaniumContent.SHOVEL, "Titanium Shovel");
        translationBuilder.add(TitaniumContent.HOE, "Titanium Hoe");
        translationBuilder.add(TitaniumContent.HELMET, "Titanium Helmet");
        translationBuilder.add(TitaniumContent.CHESTPLATE, "Titanium Chestplate");
        translationBuilder.add(TitaniumContent.LEGGINGS, "Titanium Leggings");
        translationBuilder.add(TitaniumContent.BOOTS, "Titanium Boots");
        translationBuilder.add(ReduxItems.CLOTH.get(), "Cloth");
        translationBuilder.add(ReduxItems.WHITE_ROOT.get(), "White Root");
        translationBuilder.add(ReduxItems.ENDER_QUARTZ.get(), "Ender Quartz");
        translationBuilder.add(ReduxItems.ASH.get(), "Ash");
        translationBuilder.add(ReduxItems.DEPTHMETER.get(), "Depthmeter");
        translationBuilder.add(ReduxItems.RAW_SILVER.get(), "Raw Silver");
        translationBuilder.add(ReduxItems.SILVER_INGOT.get(), "Silver Ingot");
        translationBuilder.add(ReduxItems.SILVER_SWORD.get(), "Silver Sword");
        translationBuilder.add("item.minecraft-redux.steel_nugget", "Steel Nugget");
        translationBuilder.add("item.minecraft-redux.steel_mattock", "Steel Mattock");
        translationBuilder.add("item.minecraft-redux.compound_bow", "Compound Bow");
        translationBuilder.add("item.minecraft-redux.scythe", "Scythe");
        translationBuilder.add(ReduxItems.ALLIGATOR_SCUTE.get(), "Alligator Scute");
        translationBuilder.add(ReduxItems.DOGWHISTLE.get(), "Dogwhistle");
        translationBuilder.add(ReduxItems.GLIDER.get(), "Glider");
        translationBuilder.add(ReduxItems.PADDED_SHIELD_TEMPLATE.get(), "Padded Shield Template");
        translationBuilder.add(ReduxItems.PADDED_SHIELD.get(), "Padded Shield");
        translationBuilder.add("item.minecraft.shears", "Steel Shears");
        translationBuilder.add("item.minecraft.rabbit_hide", "Tattered Leather");
        translationBuilder.add("item.minecraft.leather", "Sturdy Leather");
        translationBuilder.add("block.minecraft.campfire", "Kindling");
        translationBuilder.add(ReduxBlocks.SILVER_ORE, "Silver Ore");
        translationBuilder.add(ReduxBlocks.DEEPSLATE_SILVER_ORE, "Deepslate Silver Ore");
        translationBuilder.add(ReduxBlocks.DEEPSLATE_TITANIUM_ORE, "Deepslate Titanium Ore");
        translationBuilder.add("entity.minecraft-redux.end_enderman", "End Enderman");
        translationBuilder.add("item.minecraft-redux.end_enderman_spawn_egg", "End Enderman Spawn Egg");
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
        translationBuilder.add("enchantment.minecraft-redux.leeching", "Leeching");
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
        translationBuilder.add(com.haugen.redux.content.drop.DropBlocks.GOLDEN_GRASS, "Golden Grass");
        for (var set : WoodContent.sets()) {
            translationBuilder.add(set.planks(), set.displayName() + " Planks");
            translationBuilder.add(set.log(), set.displayName() + " Log");
            set.shapes().forEach((shape, block) -> translationBuilder.add(block, set.displayName() + " " + shape.displayName));
        }
        for (var set : StoneContent.sets()) {
            translationBuilder.add(set.base(), set.displayName());
            translationBuilder.add(set.stairs(), set.shapeDisplayName() + " Stairs");
            translationBuilder.add(set.slab(), set.shapeDisplayName() + " Slab");
            translationBuilder.add(set.wall(), set.shapeDisplayName() + " Wall");
        }
        translationBuilder.add(StoneContent.MARBLE_PILLAR, "Marble Pillar");
        translationBuilder.add(StoneContent.MARBLE_CAPSTONE, "Marble Capstone");
        translationBuilder.add(StoneContent.CARVED_LIMESTONE, "Carved Limestone");
        translationBuilder.add(com.haugen.redux.content.drop.DropBlocks.STRAW_BED, "Straw Bed");
        translationBuilder.add(com.haugen.redux.content.drop.DropBlocks.THATCH, "Thatch");
        translationBuilder.add(com.haugen.redux.content.drop.DropMobs.CREAKING, "Creaking");
        translationBuilder.add(com.haugen.redux.content.drop.DropMobs.SULFUR_CUBE, "Sulfur Cube");
        translationBuilder.add(com.haugen.redux.content.drop.DropMobs.CREAKING_SPAWN_EGG, "Creaking Spawn Egg");
        translationBuilder.add(com.haugen.redux.content.drop.DropMobs.SULFUR_CUBE_SPAWN_EGG, "Sulfur Cube Spawn Egg");
        translationBuilder.add(com.haugen.redux.content.drop.DropMobs.SULFUR_CUBE_BUCKET, "Bucket of Sulfur Cube");
        for (var block : com.haugen.redux.content.drop.DropBlocks.NATURAL_BLOCKS) {
            String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath();
            String name = java.util.Arrays.stream(path.split("_"))
                    .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
                    .collect(java.util.stream.Collectors.joining(" "));
            translationBuilder.add(block, name);
        }
    }
}
