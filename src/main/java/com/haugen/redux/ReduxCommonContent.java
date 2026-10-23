package com.haugen.redux;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import com.haugen.redux.block.ReduxBlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ReduxCommonContent {

    private ReduxCommonContent() {
    }

    public static void bootstrap() {
        blockEntityBlocks();
        flowerPots();
        for (var entry : ReduxCommonHooks.BLOCK_ENTITY_BLOCKS) entry.blocks().forEach(block -> entry.type().get().addSupportedBlock(block.get()));
        // FlowerPotBlock constructors register the vanilla empty-pot lookup in this Minecraft version.
    }

    private static void pack(String name, PackType type, String translationKey, PackSource source, boolean alwaysActive, BooleanSupplier condition) {
        ReduxCommonHooks.BUILTIN_PACKS.add(new ReduxCommonHooks.BuiltinPack(name, type, Component.translatable("pack.minecraft-redux." + translationKey), source, alwaysActive, Pack.Position.TOP, condition));
    }

    private static void blockEntityBlocks() {
        ReduxCommonHooks.BLOCK_ENTITY_BLOCKS.add(new ReduxCommonHooks.BlockEntityBlocks(() -> BlockEntityType.SIGN, List.of(
                ReduxBlocks.CYPRESS.getSign(),
                ReduxBlocks.CYPRESS.getWallSign(),
                ReduxBlocks.OLIVE.getSign(),
                ReduxBlocks.OLIVE.getWallSign()
        )));
        ReduxCommonHooks.BLOCK_ENTITY_BLOCKS.add(new ReduxCommonHooks.BlockEntityBlocks(() -> BlockEntityType.HANGING_SIGN, List.of(
                ReduxBlocks.CYPRESS.getHangingSign(),
                ReduxBlocks.CYPRESS.getHangingWallSign(),
                ReduxBlocks.OLIVE.getHangingSign(),
                ReduxBlocks.OLIVE.getHangingWallSign()
        )));
    }

    private static void flowerPots() {
        pot(ReduxBlocks.SCORCHED_GRASS, ReduxBlocks.POTTED_SCORCHED_GRASS);
        pot(ReduxBlocks.DESERT_GRASS, ReduxBlocks.POTTED_DESERT_GRASS);
        pot(ReduxBlocks.LAVENDER, ReduxBlocks.POTTED_LAVENDER);
        pot(ReduxBlocks.ORNATE_SUCCULENT, ReduxBlocks.POTTED_ORNATE_SUCCULENT);
        pot(ReduxBlocks.DROWSY_SUCCULENT, ReduxBlocks.POTTED_DROWSY_SUCCULENT);
        pot(ReduxBlocks.AUREATE_SUCCULENT, ReduxBlocks.POTTED_AUREATE_SUCCULENT);
        pot(ReduxBlocks.SAGE_SUCCULENT, ReduxBlocks.POTTED_SAGE_SUCCULENT);
        pot(ReduxBlocks.FOAMY_SUCCULENT, ReduxBlocks.POTTED_FOAMY_SUCCULENT);
        pot(ReduxBlocks.IMPERIAL_SUCCULENT, ReduxBlocks.POTTED_IMPERIAL_SUCCULENT);
        pot(ReduxBlocks.REGAL_SUCCULENT, ReduxBlocks.POTTED_REGAL_SUCCULENT);
        pot(ReduxBlocks.CYPRESS.getSapling(), ReduxBlocks.CYPRESS.getPottedSapling());
        pot(ReduxBlocks.OLIVE.getSapling(), ReduxBlocks.OLIVE.getPottedSapling());
    }

    private static void pot(Supplier<? extends Block> plant, Supplier<? extends Block> potted) {
        ReduxCommonHooks.FLOWER_POTS.add(new ReduxCommonHooks.PottedPlant(plant, potted));
    }
}
