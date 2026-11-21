package com.haugen.redux.worldgen.fabric.processor;

import com.haugen.redux.compat.platform.fabric.ProcessorTypes;
import com.haugen.redux.compat.version.VersionedNbt;
import com.haugen.redux.worldgen.processor.StructureEntityProcessor;
import com.mojang.serialization.MapCodec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.Nullable;

public final class IceologerCabinArmorStandProcessor extends StructureEntityProcessor {
    public static final MapCodec<IceologerCabinArmorStandProcessor> CODEC = MapCodec.unit(IceologerCabinArmorStandProcessor::new);

    private IceologerCabinArmorStandProcessor() {
    }

    /**
     * Inspired by use in Better Strongholds mod.
     *
     * @author YUNGNICKYOUNG
     * <a href="https://github.com/YUNG-GANG/YUNGs-Better-Strongholds">https://github.com/YUNG-GANG/YUNGs-Better-Strongholds</a>
     */
    @Override
    public StructureTemplate.StructureEntityInfo processEntity(
            ServerLevelAccessor serverWorldAccess,
            BlockPos structurePiecePos,
            BlockPos structurePieceBottomCenterPos,
            StructureTemplate.StructureEntityInfo localEntityInfo,
            StructureTemplate.StructureEntityInfo globalEntityInfo,
            StructurePlaceSettings structurePlacementData
    ) {
        if (!globalEntityInfo.nbt.getString("id").equals("minecraft:armor_stand")) {
            return globalEntityInfo;
        }

        RandomSource random = structurePlacementData.getRandom(globalEntityInfo.blockPos);
        CompoundTag newNbtCompound = globalEntityInfo.nbt.copy();
        ListTag armorItems = VersionedNbt.getList(newNbtCompound, "ArmorItems");

        if (random.nextFloat() < 0.33F) {
            CompoundTag armorItem = (CompoundTag) armorItems.getFirst();
            armorItem.putString("id", Items.LEATHER_BOOTS.toString());
            armorItem.putByte("Count", (byte) 1);
            CompoundTag itemNbt = new CompoundTag();
            itemNbt.putInt("Damage", 0);
            armorItem.put("tag", itemNbt);
        }

        if (random.nextFloat() < 0.33F) {
            CompoundTag armorItem = (CompoundTag) armorItems.get(1);
            armorItem.putString("id", Items.LEATHER_LEGGINGS.toString());
            armorItem.putByte("Count", (byte) 1);
            CompoundTag itemNbt = new CompoundTag();
            itemNbt.putInt("Damage", 0);
            armorItem.put("tag", itemNbt);
        }

        if (random.nextFloat() < 0.33F) {
            CompoundTag armorItem = (CompoundTag) armorItems.get(2);
            armorItem.putString("id", Items.LEATHER_CHESTPLATE.toString());
            armorItem.putByte("Count", (byte) 1);
            CompoundTag itemNbt = new CompoundTag();
            itemNbt.putInt("Damage", 0);
            armorItem.put("tag", itemNbt);
        }

        CompoundTag helmet = (CompoundTag) armorItems.get(3);
        helmet.putString("id", Items.LEATHER_HELMET.toString());
        helmet.putByte("Count", (byte) 1);
        CompoundTag itemNbt = new CompoundTag();
        itemNbt.putInt("Damage", 0);
        helmet.put("tag", itemNbt);

        return new StructureTemplate.StructureEntityInfo(
                globalEntityInfo.pos, globalEntityInfo.blockPos, newNbtCompound);
    }

    @Nullable
    @Override

    public StructureTemplate.StructureBlockInfo processBlock(
            LevelReader world,
            BlockPos pos,
            BlockPos pivot,
            StructureTemplate.StructureBlockInfo localEntityInfo,
            StructureTemplate.StructureBlockInfo globalEntityInfo,
            StructurePlaceSettings data
    ) {
        return globalEntityInfo;
    }

    @Override

    protected StructureProcessorType<?> getType() {
        return ProcessorTypes.ICEOLOGER_CABIN_ARMOR_STAND_PROCESSOR.get();
    }

}