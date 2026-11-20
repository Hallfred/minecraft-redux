package com.haugen.redux.content.wood;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.world.item.CreativeModeTabs;

/**
 * Add a family here once; providers and creative tabs consume the same ordered catalog.
 */
public final class WoodContent {
    private static final List<WoodSet> SETS = new ArrayList<>();

    public static final WoodSet PALM = add(WoodSet.register("Palm",
            TreeContent.register("palm", TreeContent.Profile.PALM, TreeContent.Assets.SIMPLE, "palm", net.minecraft.world.item.CreativeModeTabs.BUILDING_BLOCKS),
            WoodSet.Assets.uploaded("palm", Map.of()), WoodSet.Fallbacks.OAK));
    public static final WoodSet CYPRESS_SET = add(WoodSet.register("Cypress",
            TreeContent.register("cypress", TreeContent.Profile.DECIDUOUS, TreeContent.Assets.OAK_TEMPLATE, "cypress_tree", net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS),
            WoodSet.Assets.uploaded("cypress", Map.of("trapdoor", "trapdoor")), WoodSet.Fallbacks.OAK));
    public static final TreeContent CYPRESS = CYPRESS_SET.tree();
    public static final WoodSet PALE_OAK = add(WoodSet.register("Pale Oak",
            TreeContent.register("pale_oak", TreeContent.Profile.DECIDUOUS, TreeContent.Assets.OAK_TEMPLATE,
                    "pale_oak_tree", CreativeModeTabs.NATURAL_BLOCKS),
            WoodSet.Assets.reuse("pale_oak", "birch", Map.of("log", "stripped_birch_log",
                    "log_top", "stripped_birch_log_top", "leaves", "flowering_azalea_leaves")), WoodSet.Fallbacks.OAK));
    public static final WoodSet POPLAR = add(WoodSet.register("Poplar",
            TreeContent.register("poplar", TreeContent.Profile.DECIDUOUS, TreeContent.Assets.OAK_TEMPLATE,
                    "poplar_tree", CreativeModeTabs.NATURAL_BLOCKS),
            WoodSet.Assets.reuse("poplar", "birch", Map.of("log", "stripped_jungle_log",
                    "log_top", "stripped_jungle_log_top", "planks", "jungle_planks", "door_bottom", "jungle_door_bottom",
                    "door_top", "jungle_door_top", "door", "jungle_door", "trapdoor", "jungle_trapdoor")), WoodSet.Fallbacks.OAK));

    private WoodContent() {
    }

    private static WoodSet add(WoodSet set) {
        SETS.add(set);
        return set;
    }

    public static List<WoodSet> sets() {
        return List.copyOf(SETS);
    }

    public static void register() {
        var fire = FlammableBlockRegistry.getDefaultInstance();
        for (WoodSet set : SETS) {
            fire.add(set.log(), 5, 5);
            fire.add(set.planks(), 5, 20);
            var tree = set.tree();
            fire.add(tree.leaves, 30, 60);
            tree.parts.forEach((part, block) -> {
                if (part == TreeContent.Part.WOOD) fire.add(block, 5, 20);
            });
            var compost = net.fabricmc.fabric.api.registry.CompostingChanceRegistry.INSTANCE;
            compost.add(tree.leaves, 0.3F);
            compost.add(tree.sapling, 0.3F);
            net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.modifyEntriesEvent(tree.creativeTab).register(entries -> {
                if (tree.creativeTab.equals(net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS)) entries.accept(tree.log);
                entries.accept(tree.leaves);
                entries.accept(tree.sapling);
            });
            tree.parts.entrySet().stream().filter(entry -> entry.getKey() == TreeContent.Part.WOOD).forEach(entry ->
                    net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.modifyEntriesEvent(net.minecraft.world.item.CreativeModeTabs.BUILDING_BLOCKS)
                            .register(entries -> entries.accept(entry.getValue())));
            for (var entry : set.shapes().entrySet()) {
                if (entry.getKey().flammable) fire.add(entry.getValue(), 5, 20);
            }
        }
    }
}
