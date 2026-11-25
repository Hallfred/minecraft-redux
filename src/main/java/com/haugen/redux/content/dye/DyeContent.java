package com.haugen.redux.content.dye;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BedItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.GlazedTerracottaBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.WoolCarpetBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BedPart;
import org.jetbrains.annotations.Nullable;

public final class DyeContent {
    private static final List<ColorSet> SETS = new ArrayList<>();
    private static final Map<Item, ColorSet> DYES = new HashMap<>();
    private static final Map<String, ColorSet> COLORS = new HashMap<>();

    private DyeContent() {
    }

    public static void register() {
        registerColor("amber", DyeColor.ORANGE, 0xFFF3A10D);
        registerColor("aqua", DyeColor.CYAN, 0xFF5BA8A4);
        registerColor("indigo", DyeColor.BLUE, 0xFF7253B2);
        registerColor("maroon", DyeColor.RED, 0xFF81151A);

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS)
                .register(entries -> SETS.forEach(set -> entries.accept(set.dye())));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COLORED_BLOCKS)
                .register(entries -> SETS.forEach(set -> {
                    entries.accept(set.wool());
                    entries.accept(set.carpet());
                    entries.accept(set.terracotta());
                    entries.accept(set.glazedTerracotta());
                    entries.accept(set.glass());
                    entries.accept(set.pane());
                    entries.accept(set.candle());
                    entries.accept(set.bed());
                }));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
                .register(entries -> SETS.forEach(set -> {
                    entries.accept(set.box());
                    entries.accept(set.bed());
                }));
    }

    private static void registerColor(String name, DyeColor vanillaColor, int woolTint) {
        Item dye = ReduxItems.register(name + "_dye", new Item(new Item.Properties()));
        Block wool = registerBlock(name + "_wool", new Block(properties(Blocks.WHITE_WOOL, vanillaColor)));
        Block carpet = registerBlock(name + "_carpet",
                new WoolCarpetBlock(vanillaColor, properties(Blocks.WHITE_CARPET, vanillaColor)));
        Block terracotta = registerBlock(name + "_terracotta", new Block(properties(Blocks.WHITE_TERRACOTTA, vanillaColor)));
        Block glazedTerracotta = registerBlock(name + "_glazed_terracotta",
                new GlazedTerracottaBlock(properties(Blocks.WHITE_GLAZED_TERRACOTTA, vanillaColor)));
        Block glass = registerBlock(name + "_stained_glass",
                new StainedGlassBlock(vanillaColor, properties(Blocks.WHITE_STAINED_GLASS, vanillaColor)));
        Block pane = registerBlock(name + "_stained_glass_pane",
                new StainedGlassPaneBlock(vanillaColor, properties(Blocks.WHITE_STAINED_GLASS_PANE, vanillaColor)));
        CandleBlock candle = registerBlock(name + "_candle",
                new CandleBlock(properties(Blocks.WHITE_CANDLE, vanillaColor)));
        Block candleCake = Registry.register(BuiltInRegistries.BLOCK, MinecraftRedux.id(name + "_candle_cake"),
                new CandleCakeBlock(candle, properties(Blocks.WHITE_CANDLE_CAKE, vanillaColor)));
        ShulkerBoxBlock box = Registry.register(BuiltInRegistries.BLOCK, MinecraftRedux.id(name + "_shulker_box"),
                new ShulkerBoxBlock(null, properties(Blocks.SHULKER_BOX, vanillaColor)));
        ReduxItems.register(name + "_shulker_box", new BlockItem(box,
                new Item.Properties().stacksTo(1).component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)));
        ((FabricBlockEntityType) BlockEntityType.SHULKER_BOX).addSupportedBlock(box);

        BedBlock bed = Registry.register(BuiltInRegistries.BLOCK, MinecraftRedux.id(name + "_bed"),
                new BedBlock(vanillaColor, properties(Blocks.WHITE_BED, vanillaColor)));
        ReduxItems.register(name + "_bed", new BedItem(bed, new Item.Properties().stacksTo(1)));
        ((FabricBlockEntityType) BlockEntityType.BED).addSupportedBlock(bed);
        PoiTypes.registerBlockStates(BuiltInRegistries.POINT_OF_INTEREST_TYPE.getHolderOrThrow(PoiTypes.HOME),
                bed.getStateDefinition().getPossibleStates().stream()
                        .filter(state -> state.getValue(BedBlock.PART) == BedPart.HEAD)
                        .collect(Collectors.toSet()));

        var set = new ColorSet(name, dye, wool, carpet, terracotta, glazedTerracotta, glass, pane, candle, candleCake, box, bed, woolTint);
        SETS.add(set);
        DYES.put(dye, set);
        COLORS.put(name, set);
    }

    private static Properties properties(Block template, DyeColor color) {
        return Properties.ofFullCopy(template).mapColor(color.getMapColor());
    }

    private static <T extends Block> T registerBlock(String name, T block) {
        Registry.register(BuiltInRegistries.BLOCK, MinecraftRedux.id(name), block);
        ReduxItems.register(name, new BlockItem(block, new Item.Properties()));
        return block;
    }

    public static List<ColorSet> sets() {
        return List.copyOf(SETS);
    }

    @Nullable
    public static ColorSet byDye(Item item) {
        return DYES.get(item);
    }

    @Nullable
    public static ColorSet byName(String name) {
        return COLORS.get(name);
    }

    public record ColorSet(String name, Item dye, Block wool, Block carpet, Block terracotta, Block glazedTerracotta,
                           Block glass, Block pane, CandleBlock candle, Block candleCake, ShulkerBoxBlock box,
                           BedBlock bed, int woolTint) {
    }
}
