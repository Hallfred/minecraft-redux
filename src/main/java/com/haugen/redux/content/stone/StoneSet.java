package com.haugen.redux.content.stone;

import com.haugen.redux.registry.BlockRegistration;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.List;

/**
 * Base stone plus the standard masonry shapes, with one registration call.
 */
public record StoneSet(String name, String displayName, Block base, Block stairs, Block slab, Block wall) {
    public static StoneSet register(String name, String displayName) {
        return register(name, displayName, name);
    }

    public static StoneSet register(String name, String displayName, String shapePrefix) {
        return register(name, displayName, shapePrefix, copy(Blocks.STONE));
    }

    public static StoneSet register(String name, String displayName, String shapePrefix, BlockBehaviour.Properties properties) {
        Block base = BlockRegistration.withItem(name, new Block(properties));
        return new StoneSet(name, displayName, base,
                BlockRegistration.withItem(shapePrefix + "_stairs", new StairBlock(base.defaultBlockState(), copy(Blocks.STONE_STAIRS))),
                BlockRegistration.withItem(shapePrefix + "_slab", new SlabBlock(copy(Blocks.STONE_SLAB))),
                BlockRegistration.withItem(shapePrefix + "_wall", new WallBlock(copy(Blocks.COBBLESTONE_WALL))));
    }

    public String shapeDisplayName() { return displayName.replace(" Bricks", " Brick"); }

    private static BlockBehaviour.Properties copy(Block block) {
        return BlockBehaviour.Properties.ofFullCopy(block);
    }

    public List<Block> blocks() {
        return List.of(base, stairs, slab, wall);
    }
}
