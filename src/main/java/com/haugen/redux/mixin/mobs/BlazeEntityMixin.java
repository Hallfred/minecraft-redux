package com.haugen.redux.mixin.mobs;

import com.haugen.redux.compat.version.VersionedNbt;
import com.haugen.redux.entity.BlazeEntityAccess;
import com.haugen.redux.entity.WildfireEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(Blaze.class)
public abstract class BlazeEntityMixin extends BlazeLivingEntityMixin implements BlazeEntityAccess {
    @Unique
    private static final String WILDFIRE_UUID_NBT_NAME = "WildfireUuid";

    @Unique
    @Nullable
    private UUID friendsandfoes_wildfireUuid;

    protected BlazeEntityMixin(EntityType<? extends Monster> entityType, Level world) {
        super(entityType, world);

        this.friendsandfoes_wildfireUuid = null;
    }

    @Override

    public void friendsandfoes_writeCustomDataToNbt(CompoundTag nbt, CallbackInfo ci) {
        VersionedNbt.putUUID(nbt, WILDFIRE_UUID_NBT_NAME, this.friendsandfoes_getWildfireUuid());
    }

    @Override

    public void friendsandfoes_writeCustomDataFromNbt(CompoundTag nbt, CallbackInfo ci) {
        this.friendsandfoes_setWildfireUuid(VersionedNbt.getUUID(nbt, WILDFIRE_UUID_NBT_NAME));
    }

    @Override
    public void friendsandfoes_onDeath(DamageSource damageSource, CallbackInfo ci) {
        if (this.level() instanceof ServerLevel) {
            WildfireEntity wildfireEntity = this.friendsandfoes_getWildfire();

            if (wildfireEntity != null) {
                wildfireEntity.setSummonedBlazesCount(wildfireEntity.getSummonedBlazesCount() - 1);
            }
        }
    }

    @Unique
    @Nullable
    public UUID friendsandfoes_getWildfireUuid() {
        return this.friendsandfoes_wildfireUuid;
    }

    @Unique
    public void friendsandfoes_setWildfireUuid(@Nullable UUID uuid) {
        this.friendsandfoes_wildfireUuid = uuid;
    }

    public void friendsandfoes_setWildfire(WildfireEntity wildfire) {
        this.friendsandfoes_setWildfireUuid(wildfire.getUUID());
    }

    @Nullable
    public WildfireEntity friendsandfoes_getWildfire() {
        try {
            ServerLevel serverWorld = (ServerLevel) this.level();
            UUID uUID = this.friendsandfoes_getWildfireUuid();
            return uUID == null ? null : (WildfireEntity) serverWorld.getEntity(uUID);
        } catch (IllegalArgumentException var2) {
            return null;
        }
    }
}
