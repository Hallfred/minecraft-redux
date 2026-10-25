package com.haugen.redux.registry;

import com.google.common.collect.ImmutableSet;
import com.haugen.redux.compat.version.VersionedBlockEntityType;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.HashSet;
import java.util.Set;

/**
 * @see BlockEntityType
 */
public final class FriendsAndFoesBlockEntityTypes {
    private FriendsAndFoesBlockEntityTypes() {
    }

    public static void lateInit() {
        Set<Block> beehiveBlocks = new HashSet<>(VersionedBlockEntityType.BEEHIVE.validBlocks);
        Set<Block> modBeehiveBlocks = FriendsAndFoesBlocks.BLOCKS.stream()
                .map(RegistryEntry::get)
                .filter(item -> item instanceof BeehiveBlock)
                .map(block -> (BeehiveBlock) block).collect(ImmutableSet.toImmutableSet());
        beehiveBlocks.addAll(modBeehiveBlocks);
        VersionedBlockEntityType.BEEHIVE.validBlocks = beehiveBlocks;
    }
}
