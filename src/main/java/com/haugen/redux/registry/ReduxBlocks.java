package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.block.CopperButtonBlock;
import com.haugen.redux.block.CrabEggBlock;
import com.haugen.redux.block.DriedGhastBlock;
import com.haugen.redux.block.OxidizableButtonBlock;
import com.haugen.redux.block.PenguinEggBlock;
import com.haugen.redux.content.wood.WoodContent;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistries;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class ReduxBlocks {
    public static final Block ALLIGATOR_EGG = BlockRegistration.withItem("alligator_egg",
            new com.haugen.redux.block.AlligatorEggBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TURTLE_EGG)));
    // Stable handles retained for existing worldgen, behaviors, and feature code.
    public static final Block PALM_PLANKS = WoodContent.PALM.planks();
    public static final Block PALM_LOG = WoodContent.PALM.log();
    public static final Block PALM_LEAVES = WoodContent.PALM.tree().leaves;
    public static final Block PALM_SAPLING = WoodContent.PALM.tree().sapling;
    private static final SoundType DRIED_GHAST_SOUNDS = new SoundType(1, 1,
            sound("break"), sound("step"), sound("place"), SoundEvents.EMPTY, sound("fall"));
    public static final DriedGhastBlock DRIED_GHAST = BlockRegistration.withItem("dried_ghast",
            new DriedGhastBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .instabreak().noOcclusion().sound(DRIED_GHAST_SOUNDS)));
    public static final Item DRIED_GHAST_ITEM = DRIED_GHAST.asItem();

    public static final ResourcefulRegistry<Block> BLOCKS = ResourcefulRegistries.create(BuiltInRegistries.BLOCK, MinecraftRedux.MOD_ID);

    public static final Block SILVER_ORE = BlockRegistration.withItem("silver_ore",
            new DropExperienceBlock(UniformInt.of(3, 7), BlockBehaviour.Properties.ofFullCopy(Blocks.EMERALD_ORE)));
    public static final Block DEEPSLATE_SILVER_ORE = BlockRegistration.withItem("deepslate_silver_ore",
            new DropExperienceBlock(UniformInt.of(3, 7), BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_EMERALD_ORE)));
    public static final Block DEEPSLATE_TITANIUM_ORE = BlockRegistration.withItem("deepslate_titanium_ore",
            new DropExperienceBlock(UniformInt.of(3, 7), BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_DIAMOND_ORE)));

    public static final RegistryEntry<Block> PENGUIN_EGG = registerBlock("penguin_egg", PenguinEggBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).forceSolidOn().strength(0.5F).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final RegistryEntry<Block> CRAB_EGG = registerBlock("crab_egg", CrabEggBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).forceSolidOn().strength(0.5F).sound(SoundType.METAL).randomTicks().noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final RegistryEntry<Block> COPPER_BUTTON = registerBlock("copper_button", (properties) -> new OxidizableButtonBlock(WeatheringCopper.WeatherState.UNAFFECTED, 10, properties), () -> BlockBehaviour.Properties.of().noCollission().strength(0.5F).pushReaction(PushReaction.DESTROY).sound(SoundType.COPPER));
    public static final RegistryEntry<Block> EXPOSED_COPPER_BUTTON = registerBlock("exposed_copper_button", (properties) -> new OxidizableButtonBlock(WeatheringCopper.WeatherState.EXPOSED, 7, properties), () -> BlockBehaviour.Properties.ofFullCopy(COPPER_BUTTON.get()));
    public static final RegistryEntry<Block> WEATHERED_COPPER_BUTTON = registerBlock("weathered_copper_button", (properties) -> new OxidizableButtonBlock(WeatheringCopper.WeatherState.WEATHERED, 4, properties), () -> BlockBehaviour.Properties.ofFullCopy(COPPER_BUTTON.get()));
    public static final RegistryEntry<Block> OXIDIZED_COPPER_BUTTON = registerBlock("oxidized_copper_button", (properties) -> new OxidizableButtonBlock(WeatheringCopper.WeatherState.OXIDIZED, 1, properties), () -> BlockBehaviour.Properties.ofFullCopy(COPPER_BUTTON.get()));
    public static final RegistryEntry<Block> WAXED_COPPER_BUTTON = registerBlock("waxed_copper_button", (properties) -> new CopperButtonBlock(10, properties), () -> BlockBehaviour.Properties.ofFullCopy(COPPER_BUTTON.get()));
    public static final RegistryEntry<Block> WAXED_EXPOSED_COPPER_BUTTON = registerBlock("waxed_exposed_copper_button", (properties) -> new CopperButtonBlock(7, properties), () -> BlockBehaviour.Properties.ofFullCopy(COPPER_BUTTON.get()));
    public static final RegistryEntry<Block> WAXED_WEATHERED_COPPER_BUTTON = registerBlock("waxed_weathered_copper_button", (properties) -> new CopperButtonBlock(4, properties), () -> BlockBehaviour.Properties.ofFullCopy(COPPER_BUTTON.get()));
    public static final RegistryEntry<Block> WAXED_OXIDIZED_COPPER_BUTTON = registerBlock("waxed_oxidized_copper_button", (properties) -> new CopperButtonBlock(1, properties), () -> BlockBehaviour.Properties.ofFullCopy(COPPER_BUTTON.get()));

    private ReduxBlocks() {
    }

    private static SoundEvent sound(String action) {
        var id = MinecraftRedux.id("block.dried_ghast." + action);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void register() {
        // Class initialization registers the declarations before worldgen uses them.
    }

    private static RegistryEntry<Block> registerBlock(String id, Function<BlockBehaviour.Properties, Block> factory, Supplier<BlockBehaviour.Properties> getter) {

        return BLOCKS.register(id, () -> factory.apply(getter.get()));

    }
}
