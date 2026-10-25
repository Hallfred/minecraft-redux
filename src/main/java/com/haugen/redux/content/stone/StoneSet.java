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
        Block base = BlockRegistration.withItem(name, new Block(copy(Blocks.STONE)));
        return new StoneSet(name, displayName, base,
                BlockRegistration.withItem(name + "_stairs", new StairBlock(base.defaultBlockState(), copy(Blocks.STONE_STAIRS))),
                BlockRegistration.withItem(name + "_slab", new SlabBlock(copy(Blocks.STONE_SLAB))),
                BlockRegistration.withItem(name + "_wall", new WallBlock(copy(Blocks.COBBLESTONE_WALL))));
    }

    private static BlockBehaviour.Properties copy(Block block) {
        return BlockBehaviour.Properties.ofFullCopy(block);
    }

    public List<Block> blocks() {
        return List.of(base, stairs, slab, wall);
    }
}
