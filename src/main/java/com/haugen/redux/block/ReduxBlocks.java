package com.haugen.redux.block;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.sets.WoodSet;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.TallFlowerBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class ReduxBlocks {
	public static final WoodSet OLIVE = new WoodSet("olive");
	public static final WoodSet CYPRESS = new WoodSet("cypress");
	public static final ReduxBlockHolder<DryGrassBlock> DESERT_GRASS = registerPlant("desert_grass", DryGrassBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS));
	public static final ReduxBlockHolder<DryGrassBlock> SCORCHED_GRASS = registerPlant("scorched_grass", DryGrassBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS));
	public static final ReduxBlockHolder<CattailBlock> CATTAIL = registerPlant("cattail", CattailBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.TALL_GRASS));
	public static final ReduxBlockHolder<LavenderBushBlock> LAVENDER = registerPlant("lavender", LavenderBushBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.ALLIUM));
	public static final ReduxBlockHolder<TallFlowerBlock> SNAPDRAGON = registerPlant("snapdragon", TallFlowerBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.ROSE_BUSH));
	public static final DoublePlantBlock GOLDEN_GRASS = new DoublePlantBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TALL_GRASS));

	public static final ReduxBlockHolder<SucculentBlock> ORNATE_SUCCULENT = registerPlant("ornate_succulent",
			props -> new SucculentBlock(props), () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).sound(SoundType.GRASS).noCollission().instabreak());
	public static final ReduxBlockHolder<SucculentBlock> DROWSY_SUCCULENT = registerPlant("drowsy_succulent",
			props -> new SucculentBlock(props), () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).sound(SoundType.GRASS).noCollission().instabreak());
	public static final ReduxBlockHolder<SucculentBlock> AUREATE_SUCCULENT = registerPlant("aureate_succulent",
			props -> new SucculentBlock(props), () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).sound(SoundType.GRASS).noCollission().instabreak());
	public static final ReduxBlockHolder<SucculentBlock> SAGE_SUCCULENT = registerPlant("sage_succulent",
			props -> new SucculentBlock(props), () -> BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).sound(SoundType.GRASS).noCollission().instabreak());
	public static final ReduxBlockHolder<SucculentBlock> FOAMY_SUCCULENT = registerPlant("foamy_succulent",
			props -> new SucculentBlock(props), () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.GRASS).noCollission().instabreak());
	public static final ReduxBlockHolder<SucculentBlock> IMPERIAL_SUCCULENT = registerPlant("imperial_succulent",
			props -> new SucculentBlock(props), () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).sound(SoundType.GRASS).noCollission().instabreak());
	public static final ReduxBlockHolder<SucculentBlock> REGAL_SUCCULENT = registerPlant("regal_succulent",
			props -> new SucculentBlock(props), () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).sound(SoundType.GRASS).noCollission().instabreak());
	public static final java.util.List<ReduxBlockHolder<SucculentBlock>> SUCCULENTS = java.util.List.of(ORNATE_SUCCULENT, DROWSY_SUCCULENT, AUREATE_SUCCULENT, SAGE_SUCCULENT, FOAMY_SUCCULENT, IMPERIAL_SUCCULENT, REGAL_SUCCULENT);
	public static final ReduxBlockHolder<Block> POTTED_SCORCHED_GRASS = pot("scorched_grass", SCORCHED_GRASS);
	public static final ReduxBlockHolder<Block> POTTED_DESERT_GRASS = pot("desert_grass", DESERT_GRASS);
	public static final ReduxBlockHolder<Block> POTTED_LAVENDER = pot("lavender", LAVENDER);
	public static final ReduxBlockHolder<Block> POTTED_ORNATE_SUCCULENT = pot("ornate_succulent", ORNATE_SUCCULENT);
	public static final ReduxBlockHolder<Block> POTTED_DROWSY_SUCCULENT = pot("drowsy_succulent", DROWSY_SUCCULENT);
	public static final ReduxBlockHolder<Block> POTTED_AUREATE_SUCCULENT = pot("aureate_succulent", AUREATE_SUCCULENT);
	public static final ReduxBlockHolder<Block> POTTED_SAGE_SUCCULENT = pot("sage_succulent", SAGE_SUCCULENT);
	public static final ReduxBlockHolder<Block> POTTED_FOAMY_SUCCULENT = pot("foamy_succulent", FOAMY_SUCCULENT);
	public static final ReduxBlockHolder<Block> POTTED_IMPERIAL_SUCCULENT = pot("imperial_succulent", IMPERIAL_SUCCULENT);
	public static final ReduxBlockHolder<Block> POTTED_REGAL_SUCCULENT = pot("regal_succulent", REGAL_SUCCULENT);
	public static final Item OLIVES = Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id("olives"), new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.2F).build())));

	private static <T extends Block> ReduxBlockHolder<T> registerPlant(String name, java.util.function.Function<BlockBehaviour.Properties, T> factory, java.util.function.Supplier<BlockBehaviour.Properties> properties) {
		T block = Registry.register(BuiltInRegistries.BLOCK, MinecraftRedux.id(name), factory.apply(properties.get()));
		Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id(name), new BlockItem(block, new Item.Properties()));
		return new ReduxBlockHolder<>(block);
	}
	private static ReduxBlockHolder<Block> pot(String name, java.util.function.Supplier<? extends Block> plant) {
		return new ReduxBlockHolder<>(Registry.register(BuiltInRegistries.BLOCK, MinecraftRedux.id("potted_" + name), new FlowerPotBlock(plant.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_ALLIUM))));
	}

	private ReduxBlocks() {
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.BLOCK, MinecraftRedux.id("golden_grass"), GOLDEN_GRASS);
		Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id("golden_grass"), new BlockItem(GOLDEN_GRASS, new Item.Properties()));
		FlammableBlockRegistry.getDefaultInstance().add(GOLDEN_GRASS, 60, 100);
		CompostingChanceRegistry.INSTANCE.add(GOLDEN_GRASS, 0.5F);
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> {
			entries.addAfter(Blocks.TALL_GRASS, GOLDEN_GRASS);
			entries.accept(DESERT_GRASS.get()); entries.accept(SCORCHED_GRASS.get()); entries.accept(CATTAIL.get()); entries.accept(LAVENDER.get());
			entries.accept(SNAPDRAGON.get());
			SUCCULENTS.forEach(plant -> entries.accept(plant.get()));
			for (WoodSet set : java.util.List.of(OLIVE, CYPRESS)) { entries.accept(set.log); entries.accept(set.leaves); entries.accept(set.sapling); }
		});
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS).register(entries -> {
			for (WoodSet set : java.util.List.of(OLIVE, CYPRESS)) set.blocks.values().stream().filter(block -> block.asItem() != net.minecraft.world.item.Items.AIR && block != set.sapling && block != set.leaves).forEach(entries::accept);
		});
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> entries.accept(OLIVES));
		for (var plant : java.util.List.of(DESERT_GRASS.get(), SCORCHED_GRASS.get(), CATTAIL.get(), LAVENDER.get(),
				SNAPDRAGON.get())) {
			FlammableBlockRegistry.getDefaultInstance().add(plant, 60, 100);
			CompostingChanceRegistry.INSTANCE.add(plant, 0.65F);
		}
		SUCCULENTS.forEach(plant -> CompostingChanceRegistry.INSTANCE.add(plant.get(), 0.65F));
		for (WoodSet set : java.util.List.of(OLIVE, CYPRESS)) {
			set.blocks.values().stream().filter(block -> block != set.sapling && block != set.pottedSapling).forEach(block -> FlammableBlockRegistry.getDefaultInstance().add(block, block == set.leaves ? 30 : 5, block == set.leaves ? 60 : 20));
			CompostingChanceRegistry.INSTANCE.add(set.leaves, 0.3F); CompostingChanceRegistry.INSTANCE.add(set.sapling, 0.3F);
		}
	}
}
