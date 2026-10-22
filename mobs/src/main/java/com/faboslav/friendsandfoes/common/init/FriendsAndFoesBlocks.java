package com.faboslav.friendsandfoes.common.init;

import com.faboslav.friendsandfoes.common.block.PenguinEggBlock;
import com.faboslav.friendsandfoes.common.FriendsAndFoes;
import com.faboslav.friendsandfoes.common.block.CopperButtonBlock;
import com.faboslav.friendsandfoes.common.block.CrabEggBlock;
import com.faboslav.friendsandfoes.common.block.OxidizableButtonBlock;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistries;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.function.Function;
import java.util.function.Supplier;

import com.faboslav.friendsandfoes.common.events.client.RegisterRenderLayersEvent;

import com.faboslav.friendsandfoes.common.block.OxidizableLightningRodBlock;
import net.minecraft.world.level.block.LightningRodBlock;

import net.minecraft.client.renderer.RenderType;

import net.minecraft.core.registries.BuiltInRegistries;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;

/**
 * @see Blocks
 */
public final class FriendsAndFoesBlocks
{


	public static final ResourcefulRegistry<Block> BLOCKS = ResourcefulRegistries.create(BuiltInRegistries.BLOCK, FriendsAndFoes.MOD_ID);

	public static final RegistryEntry<Block> PENGUIN_EGG = registerBlock("penguin_egg", PenguinEggBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).forceSolidOn().strength(0.5F).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.DESTROY));

	public static final RegistryEntry<Block> BUTTERCUP = registerBlock("buttercup", (properties) -> new FlowerBlock(MobEffects.SATURATION, 6, properties), () ->  BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY));
	public static final RegistryEntry<Block> POTTED_BUTTERCUP = registerBlock("potted_buttercup", (properties) -> new FlowerPotBlock(BUTTERCUP.get(), properties), () -> BlockBehaviour.Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.DESTROY));
	public static final RegistryEntry<Block> CRAB_EGG = registerBlock("crab_egg", CrabEggBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).forceSolidOn().strength(0.5F).sound(SoundType.METAL).randomTicks().noOcclusion().pushReaction(PushReaction.DESTROY));

	public static final RegistryEntry<Block> COPPER_BUTTON = registerBlock("copper_button", (properties) -> new OxidizableButtonBlock(WeatheringCopper.WeatherState.UNAFFECTED, 10, properties), () -> BlockBehaviour.Properties.of().noCollission().strength(0.5F).pushReaction(PushReaction.DESTROY).sound(SoundType.COPPER));
	public static final RegistryEntry<Block> EXPOSED_COPPER_BUTTON = registerBlock("exposed_copper_button", (properties) -> new OxidizableButtonBlock(WeatheringCopper.WeatherState.EXPOSED, 7, properties), () -> BlockBehaviour.Properties.ofFullCopy(COPPER_BUTTON.get()));
	public static final RegistryEntry<Block> WEATHERED_COPPER_BUTTON = registerBlock("weathered_copper_button", (properties) -> new OxidizableButtonBlock(WeatheringCopper.WeatherState.WEATHERED, 4, properties), () ->BlockBehaviour.Properties.ofFullCopy(COPPER_BUTTON.get()));
	public static final RegistryEntry<Block> OXIDIZED_COPPER_BUTTON = registerBlock("oxidized_copper_button", (properties) -> new OxidizableButtonBlock(WeatheringCopper.WeatherState.OXIDIZED, 1, properties), () -> BlockBehaviour.Properties.ofFullCopy(COPPER_BUTTON.get()));
	public static final RegistryEntry<Block> WAXED_COPPER_BUTTON = registerBlock("waxed_copper_button", (properties) -> new CopperButtonBlock( 10, properties), () -> BlockBehaviour.Properties.ofFullCopy(COPPER_BUTTON.get()));
	public static final RegistryEntry<Block> WAXED_EXPOSED_COPPER_BUTTON = registerBlock("waxed_exposed_copper_button", (properties) -> new CopperButtonBlock(7, properties), () -> BlockBehaviour.Properties.ofFullCopy(COPPER_BUTTON.get()));
	public static final RegistryEntry<Block> WAXED_WEATHERED_COPPER_BUTTON = registerBlock("waxed_weathered_copper_button", (properties) -> new CopperButtonBlock(4, properties), () -> BlockBehaviour.Properties.ofFullCopy(COPPER_BUTTON.get()));
	public static final RegistryEntry<Block> WAXED_OXIDIZED_COPPER_BUTTON = registerBlock("waxed_oxidized_copper_button", (properties) -> new CopperButtonBlock(1, properties), () -> BlockBehaviour.Properties.ofFullCopy(COPPER_BUTTON.get()));

	public static final RegistryEntry<Block> EXPOSED_LIGHTNING_ROD = registerBlock("exposed_lightning_rod", (properties) -> new OxidizableLightningRodBlock(WeatheringCopper.WeatherState.EXPOSED, properties), () -> BlockBehaviour.Properties.ofFullCopy(Blocks.LIGHTNING_ROD));
	public static final RegistryEntry<Block> WEATHERED_LIGHTNING_ROD = registerBlock("weathered_lightning_rod", (properties) -> new OxidizableLightningRodBlock(WeatheringCopper.WeatherState.WEATHERED, properties), () -> BlockBehaviour.Properties.ofFullCopy(Blocks.LIGHTNING_ROD));
	public static final RegistryEntry<Block> OXIDIZED_LIGHTNING_ROD = registerBlock("oxidized_lightning_rod", (properties) -> new OxidizableLightningRodBlock(WeatheringCopper.WeatherState.OXIDIZED, properties), () -> BlockBehaviour.Properties.ofFullCopy(Blocks.LIGHTNING_ROD));
	public static final RegistryEntry<Block> WAXED_LIGHTNING_ROD = registerBlock("waxed_lightning_rod", LightningRodBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.LIGHTNING_ROD));
	public static final RegistryEntry<Block> WAXED_EXPOSED_LIGHTNING_ROD = registerBlock("waxed_exposed_lightning_rod", LightningRodBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.LIGHTNING_ROD));
	public static final RegistryEntry<Block> WAXED_WEATHERED_LIGHTNING_ROD = registerBlock("waxed_weathered_lightning_rod", LightningRodBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.LIGHTNING_ROD));
	public static final RegistryEntry<Block> WAXED_OXIDIZED_LIGHTNING_ROD = registerBlock("waxed_oxidized_lightning_rod", LightningRodBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.LIGHTNING_ROD));

	private static RegistryEntry<Block> registerBlock(String id, Function<BlockBehaviour.Properties, Block> factory, Supplier<BlockBehaviour.Properties> getter) {

		return BLOCKS.register(id, () -> factory.apply(getter.get()));

	}

	public static void registerRenderLayers(RegisterRenderLayersEvent event) {
		event.register(
			RenderType.cutout(),
			FriendsAndFoesBlocks.BUTTERCUP.get(),
			FriendsAndFoesBlocks.POTTED_BUTTERCUP.get()
		);
	}


	private FriendsAndFoesBlocks() {
	}
}
