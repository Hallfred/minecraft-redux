package com.haugen.redux.content.stone;

import com.haugen.redux.registry.BlockRegistration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import java.util.ArrayList;
import java.util.List;

/**
 * Texture-backed masonry families, including the stable marble IDs used by worldgen.
 */
public final class StoneContent {
    private static final List<StoneSet> SETS = new ArrayList<>();
    public static final StoneSet MARBLE = add(StoneSet.register("marble", "Marble", "marble",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).strength(2.0F, 6.0F)));
    public static final StoneSet MARBLE_BRICKS = add(StoneSet.register("marble_bricks", "Marble Bricks", "marble_brick",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS)));
    public static final StoneSet LIMESTONE = add(StoneSet.register("limestone", "Limestone"));
    public static final StoneSet COBBLED_LIMESTONE = add(StoneSet.register("cobbled_limestone", "Cobbled Limestone"));
    public static final StoneSet LIMESTONE_BRICKS = add(StoneSet.register("limestone_bricks", "Limestone Bricks", "limestone_brick"));
    public static final StoneSet CINNABAR = add(StoneSet.register("cinnabar", "Cinnabar"));
    public static final StoneSet CINNABAR_BRICKS = add(StoneSet.register("cinnabar_bricks", "Cinnabar Bricks", "cinnabar_brick"));
    public static final StoneSet SULFUR = add(StoneSet.register("sulfur", "Sulfur"));
    public static final StoneSet SULFUR_BRICKS = add(StoneSet.register("sulfur_bricks", "Sulfur Bricks", "sulfur_brick"));
    public static final Block CHISELED_CINNABAR = BlockRegistration.withItem("chiseled_cinnabar", new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS)));
    public static final Block CHISELED_SULFUR = BlockRegistration.withItem("chiseled_sulfur", new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS)));
    public static final Block MARBLE_PILLAR = BlockRegistration.withItem("marble_pillar",
            new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.QUARTZ_PILLAR)));
    public static final Block MARBLE_CAPSTONE = BlockRegistration.withItem("marble_capstone",
            new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.QUARTZ_PILLAR)));
    public static final Block CARVED_LIMESTONE = BlockRegistration.withItem("carved_limestone",
            new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS)));

    private StoneContent() {
    }

    private static StoneSet add(StoneSet set) {
        SETS.add(set);
        return set;
    }

    public static List<StoneSet> sets() {
        return List.copyOf(SETS);
    }

    public static List<Block> decorations() {
        return List.of(MARBLE_PILLAR, MARBLE_CAPSTONE, CARVED_LIMESTONE, CHISELED_CINNABAR, CHISELED_SULFUR);
    }

    public static void register() {
        // Initialize all declared sets before the registries freeze.
    }
}
