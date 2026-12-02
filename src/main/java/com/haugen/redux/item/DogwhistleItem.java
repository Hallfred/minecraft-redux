package com.haugen.redux.item;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class DogwhistleItem extends Item {
    private static final double RANGE = 16.0;
    private static final double RANGE_SQUARED = RANGE * RANGE;

    public DogwhistleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            var wolves = level.getEntitiesOfClass(Wolf.class, player.getBoundingBox().inflate(RANGE),
                    wolf -> wolf.isTame() && wolf.distanceToSqr(player) <= RANGE_SQUARED);
            boolean shouldSit = wolves.stream().anyMatch(wolf -> !wolf.isOrderedToSit());
            for (Wolf wolf : wolves) {
                wolf.setOrderedToSit(shouldSit);
                if (shouldSit) wolf.getNavigation().stop();
            }
            player.playSound(BuiltInRegistries.SOUND_EVENT.get(
                    ResourceLocation.withDefaultNamespace("item.goat_horn.sound.0")), 0.35F, 1.6F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}