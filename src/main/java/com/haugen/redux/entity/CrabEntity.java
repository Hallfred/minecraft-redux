package com.haugen.redux.entity;

import com.haugen.redux.block.CrabEggBlock;
import com.haugen.redux.compat.version.VersionedEntity;
import com.haugen.redux.compat.version.VersionedGameRulesProvider;
import com.haugen.redux.compat.version.VersionedNbt;
import com.haugen.redux.compat.version.VersionedProfilerProvider;
import com.haugen.redux.entity.ai.brain.CrabBrain;
import com.haugen.redux.entity.ai.control.WallClimbNavigation;
import com.haugen.redux.entity.animation.AnimatedEntity;
import com.haugen.redux.entity.animation.CrabAnimations;
import com.haugen.redux.entity.animation.animator.context.AnimationContextTracker;
import com.haugen.redux.entity.animation.animator.loader.json.AnimationHolder;
import com.haugen.redux.entity.pose.ReduxEntityPose;
import com.haugen.redux.registry.*;
import com.haugen.redux.registry.ReduxTags;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Objects;

public class CrabEntity extends Animal implements FlyingAnimal, AnimatedEntity {
    public static final float BABY_SCALE = 0.3F;
    private static final float MOVEMENT_SPEED = 0.225F;

    private static final String SIZE_NBT_NAME = "Size";
    private static final String HOME_NBT_NAME = "Home";
    private static final String HOME_NBT_NAME_X = "x";
    private static final String HOME_NBT_NAME_Y = "y";
    private static final String HOME_NBT_NAME_Z = "z";
    private static final String HAS_EGG_NBT_NAME = "HasEgg";
    private static final EntityDataAccessor<Integer> POSE_TICKS = SynchedEntityData.defineId(CrabEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ReduxEntityPose> ENTITY_POSE = SynchedEntityData.defineId(CrabEntity.class, ReduxEntityDataSerializers.ENTITY_POSE);
    private static final EntityDataAccessor<Boolean> IS_CLIMBING_WALL = SynchedEntityData.defineId(CrabEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> SIZE = SynchedEntityData.defineId(CrabEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> HAS_EGG = SynchedEntityData.defineId(CrabEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_DANCING = SynchedEntityData.defineId(CrabEntity.class, EntityDataSerializers.BOOLEAN);
    private AnimationContextTracker animationContextTracker;
    private int climbingTicks = 0;
    @Nullable
    private BlockPos dancingJukebox;
    private Home home = new Home(0, 0, 0);

    public CrabEntity(EntityType<? extends CrabEntity> entityType, Level world) {
        super(entityType, world);

        this.setEntityPose(ReduxEntityPose.IDLE);
        this.setPathfindingMalus(PathType.WATER, 0.0F);
        this.setPathfindingMalus(PathType.DOOR_IRON_CLOSED, -1.0F);
        this.setPathfindingMalus(PathType.DOOR_WOOD_CLOSED, -1.0F);
        this.setPathfindingMalus(PathType.DOOR_OPEN, -1.0F);
        this.lookControl = new CrabLookControl(this, 10);
        this.navigation = new CrabWallClimbNavigation(this, world);
    }

    public static AttributeSupplier.Builder createCrabAttributes() {

        var attributes = Mob.createMobAttributes();

        return attributes
                .add(Attributes.MAX_HEALTH, 15.0)
                .add(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.STEP_HEIGHT, 0.0F)
                .add(Attributes.SCALE);
    }

    public static boolean canSpawn(
            EntityType<? extends Animal> type,
            LevelAccessor world,

            MobSpawnType spawnReason,

            BlockPos pos,
            RandomSource random
    ) {
        return world.getBlockState(pos.below()).is(ReduxTags.BlockTags.CRABS_SPAWNABLE_ON) && CrabEggBlock.isSuitableBelow(world, pos) && isBrightEnoughToSpawn(world, pos);
    }

    @Override
    public SpawnGroupData finalizeSpawn(
            ServerLevelAccessor world,
            DifficultyInstance difficulty,

            MobSpawnType spawnReason,

            @Nullable SpawnGroupData entityData
    ) {
        SpawnGroupData superEntityData = super.finalizeSpawn(world, difficulty, spawnReason, entityData);

        this.setHome(this.getNewHome());
        this.setSize(CrabSize.getRandomCrabSize(world.getRandom()));
        this.setEntityPose(ReduxEntityPose.IDLE);
        CrabBrain.setWaveCooldown(this);

        return superEntityData;
    }

    @Override
    public AnimationContextTracker getAnimationContextTracker() {
        if (this.animationContextTracker == null) {
            this.animationContextTracker = new AnimationContextTracker();

            for (var animation : this.getTrackedAnimations()) {
                this.animationContextTracker.add(animation);
            }
        }

        return this.animationContextTracker;
    }

    @Override
    public ArrayList<AnimationHolder> getTrackedAnimations() {
        return CrabAnimations.ANIMATIONS;
    }

    @Override
    public AnimationHolder getMovementAnimation() {
        return CrabAnimations.WALK;
    }

    @Override
    public boolean isPushedByFluid() {
        return !this.isSwimming();
    }

    @Override
    public boolean shouldDiscardFriction() {
        return this.isSwimming();
    }

    @Override
    public void jumpFromGround() {
    }

    public boolean isFlying() {
        return this.onClimbable();
    }

    @Override
    public float getSpeed() {
        if (this.isBaby()) {
            return MOVEMENT_SPEED / 2.0F;
        }

        return MOVEMENT_SPEED;
    }

    @Override
    public int getCurrentAnimationTick() {
        return this.entityData.get(POSE_TICKS);
    }

    public void setCurrentAnimationTick(int keyframeAnimationTicks) {
        this.entityData.set(POSE_TICKS, keyframeAnimationTicks);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);

        builder.define(POSE_TICKS, 0);
        builder.define(ENTITY_POSE, ReduxEntityPose.IDLE);
        builder.define(IS_CLIMBING_WALL, false);
        builder.define(SIZE, CrabSize.getDefaultCrabSize().getName());
        builder.define(HAS_EGG, false);
        builder.define(IS_DANCING, false);
    }

    @Override

    public void addAdditionalSaveData(CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);

        nbt.putString(SIZE_NBT_NAME, this.getSize().getName());
        nbt.putBoolean(HAS_EGG_NBT_NAME, this.hasEgg());

        nbt.put(HOME_NBT_NAME, Home.toNbt(this.home));

    }

    @Override

    public void readAdditionalSaveData(CompoundTag saveData) {
        super.readAdditionalSaveData(saveData);

        this.setSize(Objects.requireNonNull(CrabSize.getCrabSizeByName(VersionedNbt.getString(saveData, SIZE_NBT_NAME, CrabSize.getDefaultCrabSize().getName()))));
        this.setHasEgg(VersionedNbt.getBoolean(saveData, HAS_EGG_NBT_NAME, false));

        this.setHome(Home.fromNbt(VersionedNbt.getCompound(saveData, HOME_NBT_NAME)));

    }

    @Override

    protected Brain<CrabEntity> makeBrain(Dynamic<?> dynamic) {
        return CrabBrain.create(dynamic);
    }

    @Override
    @SuppressWarnings("all")
    public Brain<CrabEntity> getBrain() {
        return (Brain<CrabEntity>) super.getBrain();
    }

    @Override
    protected float nextStep() {
        return this.moveDist + 0.175f;
    }

    @Override
    public boolean onClimbable() {
        return this.climbingTicks > 8 && this.isClimbingWall();
    }

    public boolean isClimbingWall() {
        return this.entityData.get(IS_CLIMBING_WALL);
    }

    public void setClimbingWall(boolean isClimbingWall) {
        this.entityData.set(IS_CLIMBING_WALL, isClimbingWall);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ReduxSoundEvents.ENTITY_CRAB_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ReduxSoundEvents.ENTITY_CRAB_DEATH.get();
    }

    @Override
    protected void playStepSound(
            BlockPos pos,
            BlockState state
    ) {
        if (!this.onGround() && state.liquid()) {
            return;
        }

        this.playSound(ReduxSoundEvents.ENTITY_CRAB_STEP.get(), 0.15f, 1.0f + this.random.nextFloat() * 0.2f);
    }

    @Override
    public void tick() {

        this.updateKeyframeAnimations();
        this.calculateSize();
        super.tick();

        if (!this.level().isClientSide()) {
            this.setClimbingWall(this.horizontalCollision);
        }

        if (this.isClimbingWall()) {
            this.climbingTicks++;

            var blockStateAtPos = this.getInBlockState();
            if (this.isMoving() && !blockStateAtPos.liquid() && this.climbingTicks % 6 == 0) {
                this.playStepSound(this.blockPosition(), blockStateAtPos);
            }
        } else {
            this.climbingTicks = 0;
        }

        if (this.onClimbable()) {
            Vec3 velocity = this.getDeltaMovement();
            this.setDeltaMovement(velocity.x, velocity.y * 0.33F, velocity.z);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();

        if (!(level() instanceof ServerLevel server)) return;
        long phase = level().getGameTime() + getId();
        if (phase % 5 != 0) return;
        if (dancingJukebox != null && !isNearbyPlayingJukebox(dancingJukebox)) dancingJukebox = null;
        if (dancingJukebox == null && phase % 20 == 0) {
            BlockPos center = blockPosition();
            search:
            for (int cx = (center.getX() - 7) >> 4; cx <= (center.getX() + 7) >> 4; cx++) {
                for (int cz = (center.getZ() - 7) >> 4; cz <= (center.getZ() + 7) >> 4; cz++) {
                    var chunk = server.getChunkSource().getChunkNow(cx, cz);
                    if (chunk == null) continue;
                    for (var entry : chunk.getBlockEntities().entrySet()) {
                        if (entry.getValue() instanceof JukeboxBlockEntity && isNearbyPlayingJukebox(entry.getKey())) {
                            dancingJukebox = entry.getKey().immutable();
                            break search;
                        }
                    }
                }
            }
        }
        setIsDancing(dancingJukebox != null);
    }

    private boolean isNearbyPlayingJukebox(BlockPos pos) {
        BlockPos center = blockPosition();
        return Math.abs(pos.getX() - center.getX()) <= 7 && Math.abs(pos.getY() - center.getY()) <= 7
                && Math.abs(pos.getZ() - center.getZ()) <= 7 && level().hasChunkAt(pos)
                && level().getBlockEntity(pos) instanceof JukeboxBlockEntity jukebox
                && jukebox.getSongPlayer().isPlaying();
    }

    private void updateKeyframeAnimations() {
        if (!this.level().isClientSide()) {
            this.updateCurrentAnimationTick();
        }

        AnimationHolder animationToStart = this.getAnimationByPose();

        if (animationToStart != null) {
            this.tryToStartAnimation(animationToStart);
        }
    }

    @Nullable
    public AnimationHolder getAnimationByPose() {
        AnimationHolder animation = null;

        if (this.isInEntityPose(ReduxEntityPose.IDLE) && !this.isMoving()) {
            animation = CrabAnimations.IDLE;
        } else if (this.isInEntityPose(ReduxEntityPose.WAVE)) {
            animation = CrabAnimations.WAVE;
        } else if (this.isInEntityPose(ReduxEntityPose.DANCE)) {
            animation = CrabAnimations.DANCE;
        }

        return animation;
    }

    private void tryToStartAnimation(AnimationHolder animationToStart) {
        if (this.isKeyframeAnimationRunning(animationToStart)) {
            return;
        }

        if (!this.level().isClientSide()) {
            this.setCurrentAnimationTick(animationToStart.get().lengthInTicks());
        }

        this.startKeyframeAnimation(animationToStart);
    }

    private void startKeyframeAnimation(AnimationHolder animationToStart) {
        for (var animation : this.getTrackedAnimations()) {
            if (animation == animationToStart) {
                continue;
            }

            this.stopKeyframeAnimation(animation);
        }

        this.startKeyframeAnimation(animationToStart, this.tickCount);
    }

    public void startWaveAnimation() {
        if (this.isInEntityPose(ReduxEntityPose.WAVE)) {
            return;
        }

        this.setEntityPose(ReduxEntityPose.WAVE);
    }

    public void startDanceAnimation() {
        if (this.isInEntityPose(ReduxEntityPose.DANCE)) {
            return;
        }

        this.setEntityPose(ReduxEntityPose.DANCE);
    }

    public ReduxEntityPose getEntityPose() {
        return this.entityData.get(ENTITY_POSE);
    }

    public void setEntityPose(ReduxEntityPose pose) {
        if (this.level().isClientSide()) {
            return;
        }

        this.entityData.set(ENTITY_POSE, pose);
    }

    public boolean isInEntityPose(ReduxEntityPose pose) {
        return this.getEntityPose() == pose;
    }

    @Override
    protected void customServerAiStep() {

        var level = (ServerLevel) this.level();

        var profiler = VersionedProfilerProvider.getProfiler(this);
        profiler.push("crabBrain");
        this.getBrain().tick(level, this);

        profiler.pop();
        profiler.push("crabMemoryUpdate");
        CrabBrain.updateMemories(this);
        profiler.pop();

        profiler.push("crabActivityUpdate");
        CrabBrain.updateActivities(this);
        profiler.pop();

        super.customServerAiStep();
    }

    @Override
    protected void ageBoundaryReached() {
        super.ageBoundaryReached();

        if (!this.isBaby() && VersionedGameRulesProvider.getBoolean(this, VersionedGameRulesProvider.MOB_DROPS)) {
            VersionedEntity.spawnAtLocation(this, ReduxItems.CRAB_CLAW.get().getDefaultInstance(), 1);
        }
    }

    public boolean isMoving() {
        return (this.onGround() || this.onClimbable()) && this.getDeltaMovement().lengthSqr() >= 0.0001;
    }

    @Override
    public boolean isFood(ItemStack itemStack) {
        return CrabBrain.getTemptations().test(itemStack);
    }

    @Override
    @Nullable
    public AgeableMob getBreedOffspring(ServerLevel serverWorld, AgeableMob entity) {
        CrabEntity crab = ReduxEntities.CRAB.get().create(serverWorld);

        assert crab != null;
        CrabBrain.setWaveCooldown(crab);

        return crab;
    }

    @Override
    public void spawnChildFromBreeding(ServerLevel world, Animal mate) {
        ServerPlayer serverPlayerEntity = this.getLoveCause();

        if (serverPlayerEntity == null && mate.getLoveCause() != null) {
            serverPlayerEntity = mate.getLoveCause();
        }

        if (serverPlayerEntity != null) {
            serverPlayerEntity.awardStat(Stats.ANIMALS_BRED);
            CriteriaTriggers.BRED_ANIMALS.trigger(serverPlayerEntity, this, mate, null);
        }

        this.setHasEgg(true);
        this.resetLove();
        mate.resetLove();
        RandomSource random = this.getRandom();

        if (VersionedGameRulesProvider.getBoolean(this, VersionedGameRulesProvider.MOB_DROPS)) {
            this.level().addFreshEntity(new ExperienceOrb(this.level(), this.getX(), this.getY(), this.getZ(), random.nextInt(7) + 1));
        }
    }

    @Nullable
    public GlobalPos getBurrowSpotPos() {
        return Objects.requireNonNull(this.getBrain().getMemoryInternal(ReduxMemoryModuleTypes.CRAB_BURROW_POS.get())).orElse(null);
    }

    public boolean isBurrowSpotAccessible(BlockPos pos) {
        var world = this.level();
        boolean isBlockSand = world.getBlockState(pos.below()).is(ReduxTags.BlockTags.CRAB_BURROW_SPOT_BLOCKS);
        boolean isBlockAccessible = world.isEmptyBlock(pos) && world.isEmptyBlock(pos.above());

        return isBlockSand && isBlockAccessible;
    }

    public Home getNewHome() {
        return new Home(this.position().x(), this.position().y(), this.position().z());
    }

    public Home getHome() {
        return this.home;
    }

    public void setHome(Home home) {
        this.home = home;
    }

    public Vec3 getHomePos() {
        var home = this.getHome();

        return new Vec3(
                home.x,
                home.y,
                home.z
        );
    }

    public boolean isAtHomePos() {
        return this.distanceToSqr(this.getHomePos()) < 0.1D;
    }

    public boolean isCloseToHomePos(float distance) {
        return this.distanceToSqr(this.getHomePos()) < distance;
    }

    public boolean hasEgg() {
        return this.entityData.get(HAS_EGG);
    }

    public void setHasEgg(boolean hasEgg) {
        this.entityData.set(HAS_EGG, hasEgg);
    }

    public boolean isDancing() {
        return this.entityData.get(IS_DANCING);
    }

    public void setIsDancing(boolean isDancing) {
        this.entityData.set(IS_DANCING, isDancing);
    }

    private void calculateSize() {
        this.refreshDimensions();
        this.makeBoundingBox();
    }

    public CrabSize getSize() {
        return CrabSize.getCrabSizeByName(this.entityData.get(SIZE));
    }

    private void setSize(CrabSize size) {
        this.entityData.set(SIZE, size.getName());
        this.calculateSize();
    }

    @Override
    public float getAgeScale() {
        CrabEntity.CrabSize size = this.getSize();
        float scaleModifier = size.getScaleModifier();

        if (this.isBaby()) {
            return scaleModifier * BABY_SCALE;
        }

        return scaleModifier;
    }

    public enum CrabSize {
        SMALL("small", 0.9F),
        MEDIUM("medium", 0.95F),
        BIG("big", 1.0F);

        private final String name;
        private final float scaleModifier;

        CrabSize(String name, float scaleModifier) {
            this.name = name;
            this.scaleModifier = scaleModifier;
        }

        @Nullable
        public static CrabSize getCrabSizeByName(String name) {
            for (CrabSize crabSize : CrabSize.values()) {
                if (Objects.equals(crabSize.getName(), name)) {
                    return crabSize;
                }
            }

            return null;
        }

        public static CrabSize getDefaultCrabSize() {
            return CrabSize.BIG;
        }

        public static CrabSize getRandomCrabSize(RandomSource random) {
            Object[] values = CrabSize.values();
            int min = 0;
            int max = values.length - 1;
            return (CrabSize) values[random.nextInt((max - min) + 1) + min];
        }

        public String getName() {
            return this.name;
        }

        public float getScaleModifier() {
            return this.scaleModifier;
        }
    }

    public record Home(
            double x,
            double y,
            double z
    ) {
        public static final Codec<Home> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.DOUBLE.fieldOf(HOME_NBT_NAME_X).forGetter(Home::x),
                Codec.DOUBLE.fieldOf(HOME_NBT_NAME_Y).forGetter(Home::y),
                Codec.DOUBLE.fieldOf(HOME_NBT_NAME_Z).forGetter(Home::z)
        ).apply(instance, Home::new));

        public static CompoundTag toNbt(Home home) {
            CompoundTag tag = new CompoundTag();

            tag.putDouble(HOME_NBT_NAME_X, home.x);
            tag.putDouble(HOME_NBT_NAME_Y, home.y);
            tag.putDouble(HOME_NBT_NAME_Z, home.z);

            return tag;
        }

        public static Home fromNbt(CompoundTag tag) {
            return new Home(
                    VersionedNbt.getDouble(tag, HOME_NBT_NAME_X, 0.0D),
                    VersionedNbt.getDouble(tag, HOME_NBT_NAME_Y, 0.0D),
                    VersionedNbt.getDouble(tag, HOME_NBT_NAME_Z, 0.0D)
            );
        }
    }

    class CrabLookControl extends SmoothSwimmingLookControl {
        public CrabLookControl(CrabEntity crab, int yawAdjustThreshold) {
            super(crab, yawAdjustThreshold);
        }

        public void tick() {
            if (!CrabEntity.this.onClimbable()) {
                super.tick();
            }
        }
    }

    class CrabWallClimbNavigation extends WallClimbNavigation {
        public CrabWallClimbNavigation(Mob mobEntity, Level world) {
            super(mobEntity, world);
        }

        public void tick() {
            if (!CrabEntity.this.isDancing()) {
                super.tick();
            }
        }
    }
}

