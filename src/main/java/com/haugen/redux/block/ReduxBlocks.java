package com.haugen.redux.block;

import com.haugen.redux.MinecraftRedux;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class ReduxBlocks {
    private static SoundEvent sound(String action) {
        var id = MinecraftRedux.id("block.dried_ghast." + action);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    private static final SoundType DRIED_GHAST_SOUNDS = new SoundType(1, 1,
            sound("break"), sound("step"), sound("place"), net.minecraft.sounds.SoundEvents.EMPTY, sound("fall"));
    public static final DriedGhastBlock DRIED_GHAST = Registry.register(BuiltInRegistries.BLOCK,
            MinecraftRedux.id("dried_ghast"), new DriedGhastBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY).instabreak().noOcclusion().sound(DRIED_GHAST_SOUNDS)));
    public static final Item DRIED_GHAST_ITEM = Registry.register(BuiltInRegistries.ITEM,
            MinecraftRedux.id("dried_ghast"), new BlockItem(DRIED_GHAST, new Item.Properties()));

    private ReduxBlocks() {}

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> entries.accept(DRIED_GHAST_ITEM));
    }
}
