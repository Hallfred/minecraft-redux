package com.haugen.redux;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ReduxCommonHooks {

    public static final List<BuiltinPack> BUILTIN_PACKS = new ArrayList<>();
    public static final List<BlockEntityBlocks> BLOCK_ENTITY_BLOCKS = new ArrayList<>();
    public static final List<PottedPlant> FLOWER_POTS = new ArrayList<>();

    private ReduxCommonHooks() {
    }

    public record BuiltinPack(String name, PackType type, Component displayName, PackSource source, boolean alwaysActive, Pack.Position position, BooleanSupplier condition) {
    }

    public record BlockEntityBlocks(Supplier<BlockEntityType<?>> type, List<Supplier<? extends Block>> blocks) {
    }

    public record PottedPlant(Supplier<? extends Block> plant, Supplier<? extends Block> potted) {
    }

    public enum TabVisibility {
        PARENT_AND_SEARCH_TABS,
        PARENT_TAB_ONLY,
        SEARCH_TAB_ONLY
    }

    public interface TabOutput {

        void accept(ItemStack stack, TabVisibility visibility);

        void insertAfter(ItemStack anchor, ItemStack stack, TabVisibility visibility);

        void insertBefore(ItemStack anchor, ItemStack stack, TabVisibility visibility);
    }
}
