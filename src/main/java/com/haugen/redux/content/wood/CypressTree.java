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
    public final Block log, wood, strippedLog, strippedWood, planks, leaves, sapling, pottedSapling;
    public final Block sign, wallSign, hangingSign, hangingWallSign;
    public final WoodType type;

    CypressTree() {
        this.name = "cypress";
        var setType = new BlockSetTypeBuilder().register(MinecraftRedux.id(name));
        type = new WoodTypeBuilder().register(MinecraftRedux.id(name), setType);
        log = add(name + "_log", new RotatedPillarBlock(copy(Blocks.OAK_LOG)), true);
        wood = add(name + "_wood", new RotatedPillarBlock(copy(Blocks.OAK_WOOD)), true);
        strippedLog = add("stripped_" + name + "_log", new RotatedPillarBlock(copy(Blocks.STRIPPED_OAK_LOG)), true);
        strippedWood = add("stripped_" + name + "_wood", new RotatedPillarBlock(copy(Blocks.STRIPPED_OAK_WOOD)), true);
        StrippableBlockRegistry.register(log, strippedLog);
        StrippableBlockRegistry.register(wood, strippedWood);
        planks = add(name + "_planks", new Block(copy(Blocks.OAK_PLANKS)), true);
        add(name + "_stairs", new StairBlock(planks.defaultBlockState(), copy(Blocks.OAK_STAIRS)), true);
        add(name + "_slab", new SlabBlock(copy(Blocks.OAK_SLAB)), true);
        add(name + "_fence", new FenceBlock(copy(Blocks.OAK_FENCE)), true);
        add(name + "_fence_gate", new FenceGateBlock(type, copy(Blocks.OAK_FENCE_GATE)), true);
        add(name + "_door", new DoorBlock(setType, copy(Blocks.OAK_DOOR)), true);
        add(name + "_trapdoor", new TrapDoorBlock(setType, copy(Blocks.OAK_TRAPDOOR)), true);
        add(name + "_button", new ButtonBlock(setType, 30, copy(Blocks.OAK_BUTTON)), true);
        add(name + "_pressure_plate", new PressurePlateBlock(setType, copy(Blocks.OAK_PRESSURE_PLATE)), true);
        leaves = add(name + "_leaves", new LeavesBlock(copy(Blocks.OAK_LEAVES)), true);
        var grower = new TreeGrower(MinecraftRedux.id(name).toString(), Optional.empty(),
                Optional.of(ReduxConfiguredFeatures.key(name + "_tree")), Optional.empty());
        sapling = add(name + "_sapling", new SaplingBlock(grower, copy(Blocks.OAK_SAPLING)), true);
        pottedSapling = add("potted_" + name + "_sapling", new FlowerPotBlock(sapling, copy(Blocks.POTTED_OAK_SAPLING)), false);
        sign = add(name + "_sign", new StandingSignBlock(type, copy(Blocks.OAK_SIGN)), false);
        wallSign = add(name + "_wall_sign", new WallSignBlock(type, copy(Blocks.OAK_WALL_SIGN).dropsLike(sign)), false);
        hangingSign = add(name + "_hanging_sign", new CeilingHangingSignBlock(type, copy(Blocks.OAK_HANGING_SIGN)), false);
        hangingWallSign = add(name + "_wall_hanging_sign", new WallHangingSignBlock(type, copy(Blocks.OAK_WALL_HANGING_SIGN).dropsLike(hangingSign)), false);
        Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id(name + "_sign"), new SignItem(new Item.Properties().stacksTo(16), sign, wallSign));
        Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id(name + "_hanging_sign"), new HangingSignItem(hangingSign, hangingWallSign, new Item.Properties().stacksTo(16)));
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
        BlockEntityType.SIGN.addSupportedBlock(sign);
        BlockEntityType.SIGN.addSupportedBlock(wallSign);
        BlockEntityType.HANGING_SIGN.addSupportedBlock(hangingSign);
        BlockEntityType.HANGING_SIGN.addSupportedBlock(hangingWallSign);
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
