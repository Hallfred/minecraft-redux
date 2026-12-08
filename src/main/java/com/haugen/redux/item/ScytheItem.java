package com.haugen.redux.item;

import com.haugen.redux.content.steel.SteelContent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class ScytheItem extends Item {
    public ScytheItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var center = context.getClickedPos();
        if (context.getHand() != InteractionHand.MAIN_HAND || !mature(level.getBlockState(center))) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.PASS;

        ItemStack stack = context.getItemInHand();
        if (!harvest(player, context, center)) return InteractionResult.FAIL;
        for (var pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
            if (stack.isEmpty() || player.getMainHandItem() != stack) break;
            if (!pos.equals(center)) harvest(player, context, pos.immutable());
        }
        return InteractionResult.CONSUME;
    }

    private static boolean harvest(ServerPlayer player, UseOnContext context, BlockPos pos) {
        var level = player.serverLevel();
        var stack = context.getItemInHand();
        if (!level.hasChunkAt(pos) || !mature(level.getBlockState(pos)) || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, context.getClickedFace(), stack) || !player.gameMode.destroyBlock(pos)) {
            return false;
        }
        stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        return true;
    }

    private static boolean mature(BlockState state) {
        return state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return ingredient.is(SteelContent.INGOT) || super.isValidRepairItem(stack, ingredient);
    }
}
