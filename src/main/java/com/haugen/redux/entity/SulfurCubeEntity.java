package com.haugen.redux.entity;

import com.haugen.redux.content.drop.DropMobs;
import com.haugen.redux.content.removal.ReduxContentRemovalPolicy;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.phys.Vec3;

public final class SulfurCubeEntity extends Slime {
    private static final EntityDataAccessor<ItemStack> ABSORBED =
            SynchedEntityData.defineId(SulfurCubeEntity.class, EntityDataSerializers.ITEM_STACK);

    public SulfurCubeEntity(EntityType<? extends Slime> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ABSORBED, ItemStack.EMPTY);
    }

    public ItemStack absorbed() {
        return entityData.get(ABSORBED);
    }

    private void absorb(ItemStack stack) {
        entityData.set(ABSORBED, stack.copyWithCount(1));
        setNoAi(!stack.isEmpty());
        if (!stack.isEmpty()) setPersistenceRequired();
    }

    private static boolean canStore(ItemStack stack) {
        return stack.getItem() instanceof BlockItem block && !block.getBlock().defaultBlockState().hasBlockEntity()
                && !ReduxContentRemovalPolicy.INSTANCE.removesItem(stack);
    }

    private boolean canAbsorb(ItemStack stack) {
        if (!canStore(stack)) return false;
        var state = ((BlockItem) stack.getItem()).getBlock().defaultBlockState();
        return !(state.getBlock() instanceof LeavesBlock) && !state.is(BlockTags.LEAVES)
                && state.isCollisionShapeFullBlock(level(), blockPosition());
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean full = !absorbed().isEmpty();
        if (!isTiny() && held.is(Items.BUCKET)) {
            if (!level().isClientSide) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, DropMobs.SULFUR_CUBE_BUCKET.filledWith(this), false));
                playSound(SoundEvents.BUCKET_FILL_FISH, 1, 1);
                discard();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (held.is(Items.SHEARS) && full) {
            if (!level().isClientSide) {
                spawnAtLocation(absorbed().copy());
                absorb(ItemStack.EMPTY);
                held.hurtAndBreak(1, player, Player.getSlotForHand(hand));
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isTiny() && held.is(Items.SLIME_BALL)) {
            if (!level().isClientSide) {
                setSize(2, true);
                held.consume(1, player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!full && canAbsorb(held)) {
            if (!level().isClientSide) {
                absorb(held);
                held.consume(1, player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void tick() {
        Vec3 incoming = getDeltaMovement();
        boolean airborne = !onGround();
        super.tick();
        if (level().isClientSide || !isAlive()) return;
        if (!absorbed().isEmpty() && !canAbsorb(absorbed())) {
            spawnAtLocation(absorbed().copy());
            absorb(ItemStack.EMPTY);
            return;
        }
        if (absorbed().isEmpty()) {
            if (tickCount % 10 == 0) {
                for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(0.25))) {
                    if (!item.isAlive() || item.hasPickUpDelay() || !canAbsorb(item.getItem())) continue;
                    absorb(item.getItem());
                    item.getItem().shrink(1);
                    if (item.getItem().isEmpty()) item.discard();
                    break;
                }
            }
        } else if (absorbed().getItem() instanceof BlockItem block) {
            var material = block.getBlock().defaultBlockState();
            if (material.is(Blocks.TNT) && horizontalCollision && incoming.horizontalDistanceSqr() > 0.36) {
                discard();
                level().explode(this, getX(), getY(0.5), getZ(), 2.5F, Level.ExplosionInteraction.MOB);
                return;
            }
            if (!onGround()) return;
            Vec3 velocity = getDeltaMovement();
            if (material.is(BlockTags.ICE)) {
                double factor = Math.min(1.55, 2.5 / Math.max(0.001, velocity.horizontalDistance()));
                setDeltaMovement(velocity.x * factor, velocity.y, velocity.z * factor);
            } else if (material.is(Blocks.HONEY_BLOCK)) {
                setDeltaMovement(velocity.x * 0.35, velocity.y, velocity.z * 0.35);
            } else if (material.is(Blocks.SLIME_BLOCK) && airborne && incoming.y < -0.19) {
                setDeltaMovement(velocity.x, Math.min(1.1, -incoming.y * 0.85), velocity.z);
                hasImpulse = true;
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!absorbed().isEmpty() && source.getEntity() instanceof Player player) {
            if (!level().isClientSide) {
                Vec3 direction = position().subtract(player.position()).multiply(1, 0, 1).normalize();
                float strength = absorbed().is(Items.OBSIDIAN) ? 0.45F : 0.9F;
                push(direction.x * strength, 0.24, direction.z * strength);
                hurtMarked = true;
            }
            return false;
        }
        return (!source.is(DamageTypes.FALL) || absorbed().isEmpty()) && super.hurt(source, amount);
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return !(vehicle instanceof Boat) && super.canRide(vehicle);
    }

    @Override
    protected boolean isDealsDamage() {
        return absorbed().isEmpty() && super.isDealsDamage();
    }

    @Override
    protected ParticleOptions getParticleType() {
        return ParticleTypes.WAX_ON;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        SpawnGroupData data) {
        var result = super.finalizeSpawn(level, difficulty, reason, data);
        setSize(2, true);
        return result;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!absorbed().isEmpty()) tag.put("AbsorbedBlock", absorbed().save(registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("AbsorbedBlock")) {
            var stack = ItemStack.parseOptional(registryAccess(), tag.getCompound("AbsorbedBlock"));
            absorb(canStore(stack) ? stack : ItemStack.EMPTY);
        }
    }
}
