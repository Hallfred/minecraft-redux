package com.haugen.redux.mixin.mobs;

import com.haugen.redux.util.BasicItemTrade;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WanderingTrader.class)
public abstract class WanderingTraderMixin extends AbstractVillager {
    @Unique private static final int redux$HOME_RADIUS = 10;
    @Unique private static final VillagerTrades.ItemListing[] redux$WAYSTATION_GOODS = {
            new BasicItemTrade(Items.EMERALD, Items.BREAD, 1, 4, 4, 0, 0),
            new BasicItemTrade(Items.EMERALD, Items.ARROW, 1, 6, 4, 0, 0),
            new BasicItemTrade(Items.EMERALD, Items.LANTERN, 2, 1, 2, 0, 0),
            new BasicItemTrade(Items.EMERALD, Items.CACTUS, 2, 1, 2, 0, 0),
            new BasicItemTrade(Items.EMERALD, Items.KELP, 1, 3, 2, 0, 0),
            new BasicItemTrade(Items.EMERALD, Items.SUGAR_CANE, 2, 2, 2, 0, 0)
    };

    protected WanderingTraderMixin(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data) {
        var group = super.finalizeSpawn(level, difficulty, reason, data);
        if (reason == MobSpawnType.STRUCTURE) restrictTo(blockPosition(), redux$HOME_RADIUS);
        return group;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void redux$saveHome(CompoundTag tag, CallbackInfo ci) {
        if (hasRestriction()) tag.put("WaystationHome", NbtUtils.writeBlockPos(getRestrictCenter()));
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void redux$loadHome(CompoundTag tag, CallbackInfo ci) {
        NbtUtils.readBlockPos(tag, "WaystationHome").ifPresent(pos -> restrictTo(pos, redux$HOME_RADIUS));
    }

    @Inject(method = "updateTrades", at = @At("HEAD"), cancellable = true)
    private void redux$stockWaystation(CallbackInfo ci) {
        addOffersFromItemListings(getOffers(), redux$WAYSTATION_GOODS, 3);
        ci.cancel();
    }

    @Inject(method = "rewardTradeXp", at = @At("HEAD"), cancellable = true)
    private void redux$skipExperienceReward(MerchantOffer offer, CallbackInfo ci) {
        ci.cancel();
    }
}
