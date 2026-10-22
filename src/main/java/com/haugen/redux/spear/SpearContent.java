package com.haugen.redux.spear;

import com.haugen.redux.MinecraftRedux;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import java.util.List;
import java.util.Map;

public final class SpearContent {
    public static final ResourceKey<Enchantment> LUNGE = ResourceKey.create(Registries.ENCHANTMENT, MinecraftRedux.id("lunge"));
    public static final TagKey<Item> SPEARS_TAG = TagKey.create(Registries.ITEM, MinecraftRedux.id("spears"));
    private static final Tier COPPER = new Tier() {
        public int getUses() { return 190; }
        public float getSpeed() { return 5; }
        public float getAttackDamageBonus() { return 1; }
        public int getEnchantmentValue() { return 13; }
        public net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> getIncorrectBlocksForDrops() { return Tiers.STONE.getIncorrectBlocksForDrops(); }
        public Ingredient getRepairIngredient() { return Ingredient.of(Items.COPPER_INGOT); }
    };
    public static final SpearItem WOODEN = item("wooden", Tiers.WOOD, .65F, .7F, .75F, 5, 14, 10, 15);
    public static final SpearItem STONE = item("stone", Tiers.STONE, .75F, .82F, .7F, 4.5F, 10, 9, 13.75F);
    public static final SpearItem COPPER_SPEAR = item("copper", COPPER, .85F, .82F, .65F, 4, 9, 8.25F, 12.5F);
    public static final SpearItem IRON = item("iron", Tiers.IRON, .95F, .95F, .6F, 2.5F, 8, 6.75F, 11.25F);
    public static final SpearItem GOLDEN = item("golden", Tiers.GOLD, .95F, .7F, .7F, 3.5F, 10, 8.5F, 13.75F);
    public static final SpearItem DIAMOND = item("diamond", Tiers.DIAMOND, 1.05F, 1.075F, .5F, 3, 7.5F, 6.5F, 10);
    public static final SpearItem NETHERITE = item("netherite", Tiers.NETHERITE, 1.15F, 1.2F, .4F, 2.5F, 7, 5.5F, 8.75F);
    public static final List<SpearItem> SPEARS = List.of(WOODEN, STONE, COPPER_SPEAR, IRON, GOLDEN, DIAMOND, NETHERITE);
    private static final Map<String, SoundEvent> SOUNDS = new java.util.HashMap<>();

    private SpearContent() {}

    private static SpearItem item(String name, Tier tier, float attack, float multiplier, float delay, float dismountTime,
                                  float dismountSpeed, float knockbackTime, float damageTime) {
        Item.Properties properties = new Item.Properties();
        if (tier == Tiers.NETHERITE) properties.fireResistant();
        return Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id(name + "_spear"), new SpearItem(tier,
                new SpearItem.Settings(attack, multiplier, delay, dismountTime, dismountSpeed, knockbackTime, damageTime), properties));
    }

    public static SoundEvent sound(SpearItem spear, String action) {
        return SOUNDS.get("item." + (spear == WOODEN ? "spear_wood." : "spear.") + action);
    }

    public static SoundEvent lungeSound(int level) { return SOUNDS.get("item.spear.lunge_" + level); }

    public static void register() {
        for (String family : List.of("spear", "spear_wood")) for (String action : List.of("use", "hit", "attack")) registerSound("item." + family + "." + action);
        for (int level = 1; level <= 3; level++) registerSound("item.spear.lunge_" + level);
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> SPEARS.forEach(entries::accept));
        PayloadTypeRegistry.playC2S().register(SpearJabPayload.TYPE, SpearJabPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SpearJabPayload.TYPE, (payload, context) -> SpearCombat.jab(context.player()));
    }

    private static void registerSound(String name) {
        var id = MinecraftRedux.id(name);
        SOUNDS.put(name, Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
    }
}
