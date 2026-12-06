package com.haugen.redux.mixin;

import com.haugen.redux.content.village.NaturalRaidStarter;
import com.haugen.redux.timeline.DayClock;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raids;
import net.minecraft.world.level.block.BellBlock;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Mixin(Raids.class)
abstract class NaturalRaidsMixin implements NaturalRaidStarter {
    @Unique private static final String REGIONAL_RAIDS = "ReduxRegionalRaidCooldowns";
    @Unique private static final int REGION_SIZE = 512;
    @Unique private static final long COOLDOWN = 7L * DayClock.PERIOD;
    @Unique private final Long2LongOpenHashMap redux$nextRaidByRegion = new Long2LongOpenHashMap();

    @Shadow @Final private ServerLevel level;
    @Shadow @Final private Map<Integer, Raid> raidMap;
    @Invoker("getUniqueId")
    protected abstract int redux$nextRaidId();

    @Override
    public void redux$startRegionalRaid(BlockPos settlement) {
        long now = level.getGameTime();
        long region = BlockPos.asLong(Math.floorDiv(settlement.getX(), REGION_SIZE), 0,
                Math.floorDiv(settlement.getZ(), REGION_SIZE));
        if (redux$nextRaidByRegion.get(region) > now || level.getRaidAt(settlement) != null
                || !level.isPositionEntityTicking(settlement) || !level.isVillage(settlement)) return;

        var state = level.getBlockState(settlement);
        if (!(state.getBlock() instanceof BellBlock bell)) return;

        int id = redux$nextRaidId();
        Raid raid = new Raid(id, level, settlement);
        raid.setRaidOmenLevel(1);
        raidMap.put(id, raid);
        redux$nextRaidByRegion.long2LongEntrySet().removeIf(entry -> entry.getLongValue() <= now);
        redux$nextRaidByRegion.put(region, now + COOLDOWN);
        ((Raids) (Object) this).setDirty();

        bell.attemptToRing(level, settlement, null);
    }

    @Inject(method = "save", at = @At("RETURN"))
    private void redux$saveRegionalCooldowns(CompoundTag tag, HolderLookup.Provider registries,
                                             CallbackInfoReturnable<CompoundTag> cir) {
        ListTag cooldowns = new ListTag();
        long now = level.getGameTime();
        for (var entry : redux$nextRaidByRegion.long2LongEntrySet()) {
            if (entry.getLongValue() <= now) continue;
            CompoundTag record = new CompoundTag();
            record.putLong("region", entry.getLongKey());
            record.putLong("nextRaid", entry.getLongValue());
            cooldowns.add(record);
        }
        if (!cooldowns.isEmpty()) cir.getReturnValue().put(REGIONAL_RAIDS, cooldowns);
    }

    @Inject(method = "load", at = @At("RETURN"))
    private static void redux$loadRegionalCooldowns(ServerLevel level, CompoundTag tag, CallbackInfoReturnable<Raids> cir) {
        var raids = (NaturalRaidsMixin) (Object) cir.getReturnValue();
        var cooldowns = tag.getList(REGIONAL_RAIDS, Tag.TAG_COMPOUND);
        for (int i = 0; i < cooldowns.size(); i++) {
            var record = cooldowns.getCompound(i);
            long nextRaid = record.getLong("nextRaid");
            if (nextRaid > level.getGameTime()) raids.redux$nextRaidByRegion.put(record.getLong("region"), nextRaid);
        }
    }
}
