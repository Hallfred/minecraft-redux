package com.haugen.redux.content.wood;

import com.haugen.redux.registry.BlockRegistration;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/**
 * A material family shared by registration, creative entries, and every datagen provider.
 */
public record WoodSet(String name, String displayName, TreeContent tree, Block planks, Map<Shape, Block> shapes,
                      Assets assets, Fallbacks fallbacks) {
    public WoodSet {
        var copy = new EnumMap<Shape, Block>(Shape.class);
        copy.putAll(shapes);
        shapes = Collections.unmodifiableMap(copy);
        if (shapes.size() != Shape.values().length) throw new IllegalArgumentException("Incomplete wood family: " + name);
    }

    public Block log() { return tree.log; }

    /**
     * Extend an existing tree without registering its log a second time.
     */
    public static WoodSet register(String displayName, TreeContent tree, Assets assets, Fallbacks fallbacks) {
        String name = tree.name;
        Block planks = BlockRegistration.withItem(name + "_planks", new Block(copy(Blocks.OAK_PLANKS)));
        var shapes = new EnumMap<Shape, Block>(Shape.class);
        for (Shape shape : Shape.values()) {
            Block block = switch (shape) {
                case STAIRS -> new StairBlock(planks.defaultBlockState(), copy(Blocks.OAK_STAIRS));
                case SLAB -> new SlabBlock(copy(Blocks.OAK_SLAB));
                case FENCE -> new FenceBlock(copy(Blocks.OAK_FENCE));
                case FENCE_GATE -> new FenceGateBlock(WoodType.OAK, copy(Blocks.OAK_FENCE_GATE));
                case DOOR -> new DoorBlock(BlockSetType.OAK, copy(Blocks.OAK_DOOR));
                case TRAPDOOR -> new TrapDoorBlock(BlockSetType.OAK, copy(Blocks.OAK_TRAPDOOR));
                case PRESSURE_PLATE -> new PressurePlateBlock(BlockSetType.OAK, copy(Blocks.OAK_PRESSURE_PLATE));
                case BUTTON -> new ButtonBlock(BlockSetType.OAK, 30, copy(Blocks.OAK_BUTTON));
            };
            shapes.put(shape, BlockRegistration.withItem(name + "_" + shape.suffix, block));
        }
        return new WoodSet(name, displayName, tree, planks, shapes, assets, fallbacks);
    }

    public record Fallbacks(Item boat, Item sign,
                            Item hangingSign) {
        public static final Fallbacks OAK = new Fallbacks(Items.OAK_BOAT,
                Items.OAK_SIGN, Items.OAK_HANGING_SIGN);
    }

    public record Assets(Map<String, String> textures) {
        private static final List<String> PARTS = List.of("log", "log_top", "planks", "leaves", "sapling",
                "door_bottom", "door_top", "trapdoor");
        public Assets { textures = Map.copyOf(textures); }
        public static Assets uploaded(String name, Map<String, String> overrides) {
            var paths = new LinkedHashMap<String, String>();
            for (String part : PARTS) {
                paths.put("minecraft-redux:block/" + name + "_" + part,
                        "minecraft-redux:block/" + name + "/" + overrides.getOrDefault(part, name + "_" + part));
            }
            return new Assets(paths);
        }
        public static Assets uploadedRoot(String name, Map<String, String> overrides) {
            var paths = new LinkedHashMap<String, String>();
            for (String part : PARTS) {
                paths.put("minecraft-redux:block/" + name + "_" + part,
                        "minecraft-redux:block/" + overrides.getOrDefault(part, name + "_" + part));
            }
            paths.put("minecraft-redux:item/" + name + "_door", "minecraft-redux:item/" + name + "_door");
            return new Assets(paths);
        }
        public static Assets reuse(String name, String source, Map<String, String> overrides) {
            var paths = new LinkedHashMap<String, String>();
            for (String part : PARTS) {
                paths.put("minecraft-redux:block/" + name + "_" + part,
                        "minecraft:block/" + overrides.getOrDefault(part, source + "_" + part));
            }
            paths.put("minecraft-redux:item/" + name + "_door",
                    "minecraft:item/" + overrides.getOrDefault("door", source + "_door"));
            return new Assets(paths);
        }
    }

    private static BlockBehaviour.Properties copy(Block block) {
        return BlockBehaviour.Properties.ofFullCopy(block);
    }

    public enum Shape {
        STAIRS("stairs", "Stairs"), SLAB("slab", "Slab"), FENCE("fence", "Fence"),
        FENCE_GATE("fence_gate", "Fence Gate"), DOOR("door", "Door"),
        TRAPDOOR("trapdoor", "Trapdoor"), PRESSURE_PLATE("pressure_plate", "Pressure Plate"),
        BUTTON("button", "Button");

        public final String suffix;
        public final String displayName;

        public final TagKey<Block> blockTag;
        public final Optional<TagKey<Item>> itemTag;
        public final boolean flammable;
        public final boolean cutout;

        Shape(String suffix, String displayName) {
            this.suffix = suffix;
            this.displayName = displayName;
            String category = switch (suffix) {
                case "fence_gate" -> "fence_gates";
                case "pressure_plate" -> "wooden_pressure_plates";
                case "button" -> "wooden_buttons";
                default -> "wooden_" + suffix + (suffix.equals("stairs") ? "" : "s");
            };
            var id = ResourceLocation.withDefaultNamespace(category);
            blockTag = TagKey.create(Registries.BLOCK, id);
            itemTag = suffix.equals("fence_gate") ? Optional.empty()
                    : Optional.of(TagKey.create(Registries.ITEM, id));
            flammable = Set.of("stairs", "slab", "fence", "fence_gate").contains(suffix);
            cutout = suffix.equals("door") || suffix.equals("trapdoor");
        }
    }
}
