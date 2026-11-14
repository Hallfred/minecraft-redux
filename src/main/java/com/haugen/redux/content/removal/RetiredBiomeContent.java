package com.haugen.redux.content.removal;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.BlockRegistration;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Decode already-saved blocks/items. Removal policies hide them and prevent new drops, recipes and generation. */
public final class RetiredBiomeContent {
    public static void register() {
        BlockRegistration.withItem("ash", new SnowLayerBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SNOW)) {
            @Override protected void randomTick(net.minecraft.world.level.block.state.BlockState state,
                                                net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos,
                                                net.minecraft.util.RandomSource random) { }
        });
        BlockRegistration.withItem("charred_wood", new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_LOG)
                .strength(50, 1200).requiresCorrectToolForDrops()));
        Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id("petrified_shard"), new Item(new Item.Properties()));
    }
    private RetiredBiomeContent() {}
}
