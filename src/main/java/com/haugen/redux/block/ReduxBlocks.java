package com.haugen.redux.block;

import com.haugen.redux.MinecraftRedux;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ReduxBlocks {
	public static final DoublePlantBlock GOLDEN_GRASS = new DoublePlantBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TALL_GRASS));
	public static final LavenderBushBlock LAVENDER_BUSH = new LavenderBushBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ALLIUM));

	private ReduxBlocks() {
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.BLOCK, MinecraftRedux.id("golden_grass"), GOLDEN_GRASS);
		Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id("golden_grass"), new BlockItem(GOLDEN_GRASS, new Item.Properties()));
		Registry.register(BuiltInRegistries.BLOCK, MinecraftRedux.id("lavender_bush"), LAVENDER_BUSH);
		Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id("lavender_bush"), new BlockItem(LAVENDER_BUSH, new Item.Properties()));
		FlammableBlockRegistry.getDefaultInstance().add(GOLDEN_GRASS, 60, 100);
		CompostingChanceRegistry.INSTANCE.add(GOLDEN_GRASS, 0.5F);
		FlammableBlockRegistry.getDefaultInstance().add(LAVENDER_BUSH, 60, 100);
		CompostingChanceRegistry.INSTANCE.add(LAVENDER_BUSH, 0.65F);
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> {
			entries.addAfter(Blocks.TALL_GRASS, GOLDEN_GRASS);
			entries.addAfter(Blocks.ALLIUM, LAVENDER_BUSH);
		});
	}
}
