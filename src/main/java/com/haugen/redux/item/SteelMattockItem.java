package com.haugen.redux.item;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.steel.SteelContent;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

public class SteelMattockItem extends AxeItem {
    public static final TagKey<Block> MINEABLE = TagKey.create(Registries.BLOCK, MinecraftRedux.id("mineable/mattock"));
    private static final Tier STEEL = new Tier() {
        public int getUses() { return 500; }
        public float getSpeed() { return Tiers.IRON.getSpeed(); }
        public float getAttackDamageBonus() { return Tiers.IRON.getAttackDamageBonus(); }
        public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_IRON_TOOL; }
        public int getEnchantmentValue() { return Tiers.IRON.getEnchantmentValue(); }
        public Ingredient getRepairIngredient() { return Ingredient.of(SteelContent.INGOT); }

        @Override
        public Tool createToolProperties(TagKey<Block> ignored) {
            return Tier.super.createToolProperties(MINEABLE);
        }
    };

    public SteelMattockItem(Properties properties) {
        super(STEEL, properties.attributes(createAttributes(STEEL, 6, -3.1F)));
    }
}
