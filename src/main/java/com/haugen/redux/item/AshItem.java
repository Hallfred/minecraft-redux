package com.haugen.redux.item;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;

public final class AshItem extends Item {
    public AshItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CropBlock crop)
                || !crop.isValidBonemealTarget(level, pos, state) || !state.canSurvive(level, pos)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            if (!level.setBlockAndUpdate(pos, crop.getStateForAge(crop.getAge(state) + 1))) {
                return InteractionResult.PASS;
            }
            context.getItemInHand().consume(1, context.getPlayer());
            level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 0);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
