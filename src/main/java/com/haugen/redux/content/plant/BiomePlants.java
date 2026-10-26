package com.haugen.redux.content.plant;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.block.*;
import com.haugen.redux.registry.BlockRegistration;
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
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class BiomePlants {
	public static final DryGrassBlock SCORCHED_GRASS = registerPlant("scorched_grass", DryGrassBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS));
	public static final CattailBlock CATTAIL = registerPlant("cattail", CattailBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.TALL_GRASS));
	public static final LavenderBushBlock LAVENDER = registerPlant("lavender", LavenderBushBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.ALLIUM));
	public static final DryGrassBlock GOLDEN_GRASS = (DryGrassBlock) com.haugen.redux.content.plant.ReduxPlants.GOLDEN_GRASS;

	public static final SucculentBlock ORNATE_SUCCULENT = registerPlant("ornate_succulent",
			SucculentBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).sound(SoundType.GRASS).noCollission().instabreak());
	public static final SucculentBlock DROWSY_SUCCULENT = registerPlant("drowsy_succulent",
			SucculentBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).sound(SoundType.GRASS).noCollission().instabreak());
	public static final SucculentBlock AUREATE_SUCCULENT = registerPlant("aureate_succulent",
			SucculentBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).sound(SoundType.GRASS).noCollission().instabreak());
	public static final SucculentBlock SAGE_SUCCULENT = registerPlant("sage_succulent",
			SucculentBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).sound(SoundType.GRASS).noCollission().instabreak());
	public static final SucculentBlock FOAMY_SUCCULENT = registerPlant("foamy_succulent",
			SucculentBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.GRASS).noCollission().instabreak());
	public static final SucculentBlock IMPERIAL_SUCCULENT = registerPlant("imperial_succulent",
			SucculentBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).sound(SoundType.GRASS).noCollission().instabreak());
	public static final SucculentBlock REGAL_SUCCULENT = registerPlant("regal_succulent",
			SucculentBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).sound(SoundType.GRASS).noCollission().instabreak());
	public static final java.util.List<SucculentBlock> SUCCULENTS = java.util.List.of(ORNATE_SUCCULENT, DROWSY_SUCCULENT, AUREATE_SUCCULENT, SAGE_SUCCULENT, FOAMY_SUCCULENT, IMPERIAL_SUCCULENT, REGAL_SUCCULENT);
	public static final Block POTTED_SCORCHED_GRASS = pot("scorched_grass", SCORCHED_GRASS);
	public static final Block POTTED_GOLDEN_GRASS = pot("golden_grass", GOLDEN_GRASS);
	public static final Block POTTED_LAVENDER = pot("lavender", LAVENDER);
	public static final Block POTTED_ORNATE_SUCCULENT = pot("ornate_succulent", ORNATE_SUCCULENT);
	public static final Block POTTED_DROWSY_SUCCULENT = pot("drowsy_succulent", DROWSY_SUCCULENT);
	public static final Block POTTED_AUREATE_SUCCULENT = pot("aureate_succulent", AUREATE_SUCCULENT);
	public static final Block POTTED_SAGE_SUCCULENT = pot("sage_succulent", SAGE_SUCCULENT);
	public static final Block POTTED_FOAMY_SUCCULENT = pot("foamy_succulent", FOAMY_SUCCULENT);
	public static final Block POTTED_IMPERIAL_SUCCULENT = pot("imperial_succulent", IMPERIAL_SUCCULENT);
	public static final Block POTTED_REGAL_SUCCULENT = pot("regal_succulent", REGAL_SUCCULENT);

	private static <T extends Block> T registerPlant(String name, java.util.function.Function<BlockBehaviour.Properties, T> factory, java.util.function.Supplier<BlockBehaviour.Properties> properties) {
		return BlockRegistration.withItem(name, factory.apply(properties.get()));
	}
	private static Block pot(String name, Block plant) {
		return BlockRegistration.withoutItem("potted_" + name, new FlowerPotBlock(plant, BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_ALLIUM)));
	}

	private BiomePlants() {
	}

	public static void register() {
		FlammableBlockRegistry.getDefaultInstance().add(GOLDEN_GRASS, 60, 100);
		CompostingChanceRegistry.INSTANCE.add(GOLDEN_GRASS, 0.5F);
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> {
			entries.addAfter(Blocks.TALL_GRASS, GOLDEN_GRASS);
			entries.accept(SCORCHED_GRASS); entries.accept(CATTAIL); entries.accept(LAVENDER);
			SUCCULENTS.forEach(plant -> entries.accept(plant));
		});
		for (var plant : java.util.List.of(SCORCHED_GRASS, CATTAIL, LAVENDER)) {
			FlammableBlockRegistry.getDefaultInstance().add(plant, 60, 100);
			CompostingChanceRegistry.INSTANCE.add(plant, 0.65F);
		}
		SUCCULENTS.forEach(plant -> CompostingChanceRegistry.INSTANCE.add(plant, 0.65F));
	}
}
