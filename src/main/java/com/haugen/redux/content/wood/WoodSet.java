package com.haugen.redux.content.wood;

import com.haugen.redux.registry.BlockRegistration;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * A material family shared by registration, creative entries, and every datagen provider.
 */
public record WoodSet(String name, String displayName, Block log, Block planks, Map<Shape, Block> shapes) {
    public WoodSet {
        var copy = new EnumMap<Shape, Block>(Shape.class);
        copy.putAll(shapes);
        shapes = Collections.unmodifiableMap(copy);
    }

    /**
     * A full family, deliberately excluding the stripped/all-bark blocks Redux removes.
     */
    public static WoodSet register(String name, String displayName) {
        return register(name, displayName, true);
    }

    /**
     * Preserve the existing Palm palette without introducing new gameplay content.
     */
    public static WoodSet registerBasic(String name, String displayName) {
        return register(name, displayName, false);
    }

    private static WoodSet register(String name, String displayName, boolean full) {
        Block planks = BlockRegistration.withItem(name + "_planks", new Block(copy(Blocks.OAK_PLANKS)));
        Block log = BlockRegistration.withItem(name + "_log", new RotatedPillarBlock(copy(Blocks.OAK_LOG)));
        var shapes = new EnumMap<Shape, Block>(Shape.class);
        if (full) {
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
        }
        return new WoodSet(name, displayName, log, planks, shapes);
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

        Shape(String suffix, String displayName) {
            this.suffix = suffix;
            this.displayName = displayName;
        }
    }
}
