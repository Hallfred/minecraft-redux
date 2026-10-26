package com.haugen.redux.content.wood;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.worldgen.ReduxConfiguredFeatures;
import net.fabricmc.fabric.api.object.builder.v1.block.type.BlockSetTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.fabricmc.fabric.api.registry.StrippableBlockRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.WoodType;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Collections;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Cypress tree blocks, including legacy building blocks retained for saved worlds. */
public final class CypressTree {
    public final String name;
    private final Map<String, Block> entries = new LinkedHashMap<>();
    public final Map<String, Block> blocks;
    public final Block log, wood, leaves, sapling, pottedSapling;
    public final WoodType type;

    CypressTree() {
        this.name = "cypress";
        var setType = new BlockSetTypeBuilder().register(MinecraftRedux.id(name));
        type = new WoodTypeBuilder().register(MinecraftRedux.id(name), setType);
        log = add(name + "_log", new RotatedPillarBlock(copy(Blocks.OAK_LOG)), true);
        wood = add(name + "_wood", new RotatedPillarBlock(copy(Blocks.OAK_WOOD)), true);
        leaves = add(name + "_leaves", new LeavesBlock(copy(Blocks.OAK_LEAVES)), true);
        var grower = new TreeGrower(MinecraftRedux.id(name).toString(), Optional.empty(),
                Optional.of(ReduxConfiguredFeatures.key(name + "_tree")), Optional.empty());
        sapling = add(name + "_sapling", new SaplingBlock(grower, copy(Blocks.OAK_SAPLING)), true);
        pottedSapling = add("potted_" + name + "_sapling", new FlowerPotBlock(sapling, copy(Blocks.POTTED_OAK_SAPLING)), false);
        blocks = Collections.unmodifiableMap(entries);
    }

    private Block add(String id, Block block, boolean item) {
        Registry.register(BuiltInRegistries.BLOCK, MinecraftRedux.id(id), block);
        if (item) Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id(id), new BlockItem(block, new Item.Properties()));
        entries.put(id, block);
        return block;
    }
    private static BlockBehaviour.Properties copy(Block block) { return BlockBehaviour.Properties.ofFullCopy(block); }
    void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(output -> {
            output.accept(log); output.accept(leaves); output.accept(sapling);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS).register(output ->
                blocks.values().stream().filter(block -> block.asItem() != Items.AIR && block != sapling && block != leaves)
                        .forEach(output::accept));
        var fire = FlammableBlockRegistry.getDefaultInstance();
        blocks.values().stream().filter(block -> block != sapling && block != pottedSapling)
                .forEach(block -> fire.add(block, block == leaves ? 30 : 5, block == leaves ? 60 : 20));
        CompostingChanceRegistry.INSTANCE.add(leaves, 0.3F);
        CompostingChanceRegistry.INSTANCE.add(sapling, 0.3F);
    }
}
