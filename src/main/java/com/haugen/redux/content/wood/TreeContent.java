package com.haugen.redux.content.wood;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.block.PalmSaplingBlock;
import com.haugen.redux.registry.BlockRegistration;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.object.builder.v1.block.type.BlockSetTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Tree members and their asset ownership belong to the same declaration as the building family. */
public final class TreeContent {
    public enum Assets { SIMPLE, OAK_TEMPLATE }
    public enum Profile { PALM, DECIDUOUS, DARK_OAK }
    public enum Part {
        LOG("log", "oak_log"), WOOD("wood", "oak_wood"), LEAVES("leaves", "oak_leaves"),
        SAPLING("sapling", "oak_sapling"), POTTED_SAPLING("sapling", "potted_oak_sapling");
        public final String suffix, template;
        Part(String suffix, String template) { this.suffix = suffix; this.template = template; }
    }

    public final String name;
    public final Block log, leaves, sapling;
    public final Map<Part, Block> parts;
    public final Assets assets;
    public final ResourceKey<CreativeModeTab> creativeTab;

    private TreeContent(String name, Assets assets, String feature, Profile profile, ResourceKey<CreativeModeTab> creativeTab) {
        boolean palm = profile == Profile.PALM;
        this.name = name;
        this.assets = assets;
        this.creativeTab = creativeTab;
        var entries = new EnumMap<Part, Block>(Part.class);
        log = add(entries, Part.LOG, new RotatedPillarBlock(copy(Blocks.OAK_LOG)));
        leaves = add(entries, Part.LEAVES, new LeavesBlock(palm ? copy(Blocks.OAK_LEAVES).noOcclusion() : copy(Blocks.OAK_LEAVES)));
        var tree = Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, MinecraftRedux.id(feature)));
        var grower = profile == Profile.DARK_OAK
                ? new TreeGrower(MinecraftRedux.id(name).toString(), tree, Optional.empty(), Optional.empty())
                : new TreeGrower(MinecraftRedux.id(name).toString(), Optional.empty(), tree, Optional.empty());
        sapling = add(entries, Part.SAPLING, palm ? new PalmSaplingBlock(grower, copy(Blocks.OAK_SAPLING))
                : new SaplingBlock(grower, copy(Blocks.OAK_SAPLING)));
        if (!palm) {
            new WoodTypeBuilder().register(MinecraftRedux.id(name),
                    new BlockSetTypeBuilder().register(MinecraftRedux.id(name)));
            add(entries, Part.WOOD, new RotatedPillarBlock(copy(Blocks.OAK_WOOD)));
            add(entries, Part.POTTED_SAPLING, new FlowerPotBlock(sapling, copy(Blocks.POTTED_OAK_SAPLING)));
        }
        parts = Collections.unmodifiableMap(entries);
    }

    public static TreeContent register(String name, Profile profile, Assets assets, String feature,
                                       ResourceKey<CreativeModeTab> creativeTab) {
        return new TreeContent(name, assets, feature, profile, creativeTab);
    }

    private Block add(Map<Part, Block> entries, Part part, Block block) {
        String path = part == Part.POTTED_SAPLING ? "potted_" + name + "_sapling" : name + "_" + part.suffix;
        if (part == Part.POTTED_SAPLING) Registry.register(BuiltInRegistries.BLOCK, MinecraftRedux.id(path), block);
        else BlockRegistration.withItem(path, block);
        entries.put(part, block);
        return block;
    }

    private static BlockBehaviour.Properties copy(Block block) { return BlockBehaviour.Properties.ofFullCopy(block); }
}
