package com.haugen.redux.entity;

import com.haugen.redux.registry.ReduxTags;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public final class IllagerHunter extends AbstractIllager implements RangedAttackMob {
    private static final int SPAWN_SEPARATION = 64;
    private static final int HUNT_COOLDOWN = 1_200;
    private long nextHuntTick;

    public IllagerHunter(EntityType<? extends IllagerHunter> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    public static boolean checkSpawnRules(EntityType<IllagerHunter> type, ServerLevelAccessor level, MobSpawnType reason,
                                          BlockPos pos, RandomSource random) {
        return checkAnyLightMonsterSpawnRules(type, level, reason, pos, random)
                && level.getBiome(pos).is(ReduxTags.Biomes.HAS_ILLAGER_HUNTER)
                && pos.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ())
                && level.getEntitiesOfClass(IllagerHunter.class, new AABB(pos).inflate(SPAWN_SEPARATION)).isEmpty();
    }

    @Override
    protected void registerGoals() {
        // Raiders' default goals include patrols and village raids.
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new RangedBowAttackGoal<>(this, 0.8, 35, 12));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Animal.class, true,
                this::isForestPrey) {
            @Override
            public boolean canUse() {
                return level().getGameTime() >= nextHuntTick
                        && level().getBiome(blockPosition()).is(ReduxTags.Biomes.HAS_ILLAGER_HUNTER) && super.canUse();
            }
        });
    }

    private boolean isForestPrey(LivingEntity animal) {
        return animal.getType().is(ReduxTags.EntityTypes.ILLAGER_HUNTER_PREY) && !animal.isBaby()
                && !animal.hasCustomName() && !(animal instanceof TamableAnimal pet && pet.isTame())
                && level().getBiome(animal.blockPosition()).is(ReduxTags.Biomes.HAS_ILLAGER_HUNTER);
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return level.getBiome(pos).is(ReduxTags.Biomes.HAS_ILLAGER_HUNTER) ? 10 : 0;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data) {
        var group = super.finalizeSpawn(level, difficulty, reason, data);
        setCanJoinRaid(false);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        setDropChance(EquipmentSlot.MAINHAND, 0);
        return group;
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        if (victim.getType().is(ReduxTags.EntityTypes.ILLAGER_HUNTER_PREY)) {
            nextHuntTick = level.getGameTime() + HUNT_COOLDOWN;
        }
        return super.killedEntity(level, victim);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("NextHunt", nextHuntTick);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextHuntTick = tag.getLong("NextHunt");
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        var bow = getItemInHand(ProjectileUtil.getWeaponHoldingHand(this, Items.BOW));
        var arrow = ProjectileUtil.getMobArrow(this, getProjectile(bow), power, bow);
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        double dy = target.getY(1.0 / 3.0) - arrow.getY();
        arrow.shoot(dx, dy + Math.hypot(dx, dz) * 0.2, dz, 1.6F, 5);
        level().addFreshEntity(arrow);
        playSound(SoundEvents.SKELETON_SHOOT, 1, 1 / (getRandom().nextFloat() * 0.4F + 0.8F));
    }

    @Override
    public IllagerArmPose getArmPose() {
        return isAggressive() ? IllagerArmPose.BOW_AND_ARROW : IllagerArmPose.NEUTRAL;
    }

    @Override
    public boolean canBeLeader() {
        return false;
    }

    @Override
    public boolean canJoinPatrol() {
        return false;
    }

    @Override
    public boolean canJoinRaid() {
        return false;
    }

    @Override
    public boolean isPreventingPlayerRest(Player player) {
        return getTarget() == player;
    }

    @Override
    public void applyRaidBuffs(ServerLevel level, int wave, boolean unused) {}

    @Override
    public SoundEvent getCelebrateSound() {
        return SoundEvents.PILLAGER_CELEBRATE;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PILLAGER_DEATH;
    }
}
