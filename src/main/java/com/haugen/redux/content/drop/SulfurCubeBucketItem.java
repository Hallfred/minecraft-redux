package com.haugen.redux.content.drop;

import com.haugen.redux.entity.SulfurCubeEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;

public final class SulfurCubeBucketItem extends Item {
    public SulfurCubeBucketItem(Properties properties) {
        super(properties);
    }

    public ItemStack filledWith(SulfurCubeEntity cube) {
        var contents = new CompoundTag();
        cube.addAdditionalSaveData(contents);
        ItemStack stack = new ItemStack(this);
        stack.set(DataComponents.BUCKET_ENTITY_DATA, CustomData.of(contents));
        if (cube.hasCustomName()) stack.set(DataComponents.CUSTOM_NAME, cube.getCustomName());
        return stack;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        if (player == null || !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.FAIL;
        }
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        if (!release(level, pos, context.getItemInHand())) return InteractionResult.FAIL;
        player.setItemInHand(context.getHand(),
                ItemUtils.createFilledResult(context.getItemInHand(), player, new ItemStack(Items.BUCKET)));
        return InteractionResult.CONSUME;
    }

    boolean release(ServerLevel level, BlockPos pos, ItemStack stack) {
        if (!level.getWorldBorder().isWithinBounds(pos) || !level.getBlockState(pos).canBeReplaced()) return false;
        var cube = DropMobs.SULFUR_CUBE.create(level);
        if (cube == null) return false;
        cube.setSize(2, true);
        var contents = stack.get(DataComponents.BUCKET_ENTITY_DATA);
        if (contents != null) cube.readAdditionalSaveData(contents.copyTag());
        cube.setCustomName(stack.get(DataComponents.CUSTOM_NAME));
        cube.setPersistenceRequired();
        cube.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        if (!level.noCollision(cube) || !level.addFreshEntity(cube)) return false;
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_FISH, SoundSource.BLOCKS, 1, 1);
        return true;
    }
}
