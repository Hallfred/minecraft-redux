package com.haugen.redux.entity;

import java.util.EnumSet;
import java.util.List;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.MoverType;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Redux alligator v0.5.1: player awareness and bounded territorial defense,
 * retaining shore-aware ambush pathing and voluntary bank exits.
 */
// Minecraft owns the borrowed Level instances; this entity must never close them.
@SuppressWarnings("resource")
@MethodsReturnNonnullByDefault
public class AlligatorEntity extends PathfinderMob implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.alligator.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.alligator.walk");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("animation.alligator.swim");
    private static final RawAnimation BITE = RawAnimation.begin().thenPlay("animation.alligator.bite");

    // From v0.2: avoid flickering between walk and idle on brief pathfinding pauses.
    private static final int MOVE_GRACE_TICKS = 6;
    private static final double MOVE_SPEED_THRESHOLD_SQR = 0.000025D;
    private int lastObservedMovementTick = -100;

    // Server-side: allow long periods in one habitat before choosing to change.
    private boolean previousWaterState;
    private int habitatTicks;

    // Crocodilians remain submerged for much longer than they surface.
    // These are behavior timers, not oxygen meters (v0.3 still prevents drowning).
    private boolean submergedPhase = true;
    private int waterPhaseTicks;
    private double lurkingDepth = 1.8D; // feet below the water surface in blocks
    private boolean leavingForShore;
    private int shoreHopTicks;
    // Voluntary shore trips: pause to bask, then eventually return to water.
    // A retry cooldown prevents repeated failed attempts against bad banks.
    private int baskingTicks;
    private int baskingStillTicks;
    private int shoreRetryCooldownTicks;

    // The ambush goal owns short prey pursuits without creating a persistent
    // combat target. This means retaliation still preempts hunting cleanly.
    private boolean hunting;
    private boolean huntingLunge;
    private boolean huntingShore;
    private boolean returnToWaterAfterHunt;
    private int huntCooldownTicks;
    private int territorialCooldownTicks;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public AlligatorEntity(EntityType<? extends AlligatorEntity> type, Level level) {
        super(type, level);
        // Both shores and water are valid pathfinding terrain.
        this.setPathfindingMalus(PathType.WATER, 0.0F);
        // The last argument enables a constant upward buoyancy term. Disable it;
        // we control depth smoothly below in travel(), instead of surfacing constantly.
        this.moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 1.3F, 0.8F, false);
        this.previousWaterState = this.isInWater();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.18)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        AmphibiousPathNavigation navigation = new AmphibiousPathNavigation(this, level);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        // Retaliation takes priority over territorial defense and prey hunting.
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        this.goalSelector.addGoal(3, new AmbushHuntGoal(this, true));
        this.goalSelector.addGoal(4, new AmbushHuntGoal(this, false));
        this.goalSelector.addGoal(5, new ShoreTransitionGoal(this));
        this.goalSelector.addGoal(6, new BaskingGoal(this));
        this.goalSelector.addGoal(7, new WaterRoamGoal(this));
        this.goalSelector.addGoal(8, new ShallowWaterRoamGoal(this));
        this.goalSelector.addGoal(9, new LandRoamGoal(this));
        this.goalSelector.addGoal(9, new WatchNearbyPlayerGoal(this));
        this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));

        // Persistent combat targets are used only for retaliation; hunting has its own goal.
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) {
            if (this.territorialCooldownTicks > 0) this.territorialCooldownTicks--;
            if (this.shoreHopTicks > 0) this.shoreHopTicks--;
            if (this.huntCooldownTicks > 0) {
                this.huntCooldownTicks--;
            }
            if (this.shoreRetryCooldownTicks > 0) {
                this.shoreRetryCooldownTicks--;
            }
            boolean wet = this.isInWater();
            if (wet) {
                this.returnToWaterAfterHunt = false;
                this.baskingTicks = 0;
                this.baskingStillTicks = 0;
            } else {
                if (this.baskingTicks > 0) this.baskingTicks--;
                if (this.baskingStillTicks > 0) this.baskingStillTicks--;
            }
            if (wet != this.previousWaterState) {
                this.previousWaterState = wet;
                this.habitatTicks = 0;
                if (wet) {
                    beginSubmergedPhase();
                }
            } else {
                this.habitatTicks++;
            }

            if (wet && --this.waterPhaseTicks <= 0) {
                if (this.submergedPhase) {
                    this.submergedPhase = false;
                    this.waterPhaseTicks = 100 + this.getRandom().nextInt(80); // 5-9 s
                } else {
                    beginSubmergedPhase();
                }
            }
        }
    }

    private void beginSubmergedPhase() {
        this.submergedPhase = true;
        this.waterPhaseTicks = 600 + this.getRandom().nextInt(500); // 30-55 s
        this.lurkingDepth = 1.65D + this.getRandom().nextDouble() * 0.65D;
    }

    @Override
    protected int decreaseAirSupply(int currentAir) {
        // Temporary for this locomotion milestone: no drowning while testing.
        // canBreatheUnderwater() is final in Minecraft 1.21.1; preserve air here.
        // A later update can replace this with breath-holding + surfacing AI.
        return currentAir;
    }

    @Override
    public void travel(Vec3 input) {
        // Swimming acceleration and drag; vanilla land physics unchanged.
        if (this.isInWater() && this.isEffectiveAi()) {
            this.moveRelative(0.075F, input);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.88D));

            // A submerged lurker should not be pushed back down when it needs
            // to reach a shoreline. While pursuing land prey (or taking a
            // voluntary shore trip), smoothly guide the body toward the
            // waterline. This is physical movement, not teleportation.
            if (!this.level().isClientSide() && this.getTarget() == null
                    && (!this.huntingLunge || this.huntingShore)
                    && this.shoreHopTicks == 0) {
                WaterColumn column = findWaterColumn(this.blockPosition());
                boolean shorelineApproach = this.huntingShore || this.leavingForShore;
                if (column != null && (shorelineApproach || column.depth() >= 2)) {
                    double desiredY = shorelineApproach
                            ? column.surfacedFeetY()
                            : this.submergedPhase
                                    ? column.submergedFeetY(this.lurkingDepth)
                                    : column.surfacedFeetY();
                    double correction = depthCorrection(desiredY, shorelineApproach);
                    Vec3 motion = this.getDeltaMovement();
                    double maxRise = this.leavingForShore ? 0.27D
                            : shorelineApproach ? 0.15D : 0.085D;
                    double vertical = Math.clamp(motion.y + correction, -0.085D, maxRise);
                    this.setDeltaMovement(motion.x, vertical, motion.z);
                }
            }
        } else {
            super.travel(input);
        }
    }

    private double depthCorrection(double desiredY, boolean shorelineApproach) {
        double error = desiredY - this.getY();
        return shorelineApproach
                ? Math.clamp(error * 0.085D, -0.010D, 0.055D)
                : Math.clamp(error * 0.026D, -0.025D, 0.025D);
    }

    /** Query the chunk source without loading a missing chunk. */
    private static boolean isLoaded(Level level, BlockPos pos) {
        return level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean successful = super.doHurtTarget(target);
        if (successful && !this.level().isClientSide()) {
            this.triggerAnim("bite", "bite");
        }
        return successful;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 3, state -> {
            boolean movingThisFrame = state.isMoving()
                    || this.getDeltaMovement().horizontalDistanceSqr() > MOVE_SPEED_THRESHOLD_SQR;
            if (movingThisFrame) {
                this.lastObservedMovementTick = this.tickCount;
            }
            boolean moving = movingThisFrame
                    || this.tickCount - this.lastObservedMovementTick <= MOVE_GRACE_TICKS;
            if (moving) {
                return state.setAndContinue(this.isInWater() ? SWIM : WALK);
            }
            return state.setAndContinue(IDLE);
        }));
        controllers.add(new AnimationController<>(this, "bite", 0, state -> PlayState.STOP)
                .triggerableAnim("bite", BITE));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }

    /**
     * Intentionally small prey list for v0.4: no players, villagers, pets or
     * large farm animals. Extend carefully after in-game balance testing.
     */
    private static boolean isSmallPrey(LivingEntity animal) {
        EntityType<?> type = animal.getType();
        return type == EntityType.CHICKEN || type == EntityType.RABBIT
                || type == EntityType.FROG || type == EntityType.COD
                || type == EntityType.SALMON;
    }

    /** Fish may be hunted in water; land animals must be near a shore. */
    private boolean isValidShorePrey(LivingEntity animal) {
        if (!animal.isAlive() || !isSmallPrey(animal)) return false;
        if ((animal.getType() == EntityType.COD || animal.getType() == EntityType.SALMON)
                && animal.isInWater()) return true;
        BlockPos p = animal.blockPosition();
        // Avoid forcing chunks to load at the edge of a player's view.
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz > 10) continue;
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos water = p.offset(dx, dy, dz);
                    if (isLoaded(this.level(), water)
                            && this.level().getFluidState(water).is(FluidTags.WATER)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean isTerritorialPlayer(Player player) {
        return this.level().getDifficulty() != Difficulty.PEACEFUL
                && player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    /** Watch visible nearby players without interrupting shoreline movement. */
    private static final class WatchNearbyPlayerGoal extends Goal {
        private final AlligatorEntity alligator;
        private Player watchedPlayer;

        private WatchNearbyPlayerGoal(AlligatorEntity alligator) {
            this.alligator = alligator;
            this.setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.alligator.getTarget() != null || this.alligator.hunting) return false;
            this.watchedPlayer = null;
            double bestDistance = 8.0D * 8.0D;
            for (Player player : this.alligator.level().getEntitiesOfClass(
                    Player.class, this.alligator.getBoundingBox().inflate(8.0D),
                    this.alligator::isTerritorialPlayer)) {
                double distance = this.alligator.distanceToSqr(player);
                if (distance <= bestDistance && this.alligator.hasLineOfSight(player)) {
                    bestDistance = distance;
                    this.watchedPlayer = player;
                }
            }
            return this.watchedPlayer != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.watchedPlayer != null && !this.alligator.hunting
                    && this.alligator.getTarget() == null
                    && this.alligator.isTerritorialPlayer(this.watchedPlayer)
                    && this.alligator.distanceToSqr(this.watchedPlayer) <= 64.0D
                    && this.alligator.hasLineOfSight(this.watchedPlayer);
        }

        @Override
        public void tick() {
            if (this.watchedPlayer != null) {
                this.alligator.getLookControl().setLookAt(this.watchedPlayer, 35.0F, 30.0F);
            }
        }

        @Override
        public void stop() {
            this.watchedPlayer = null;
        }
    }

    /**
     * Describe a contiguous vertical column of water. A 2-block-deep pool has
     * enough space for our 0.75-block-tall alligator to hide its back under water.
     */
    private record WaterColumn(int bottomY, int topY) {
        int depth() {
            return topY - bottomY + 1;
        }

        double submergedFeetY(double depthFromSurface) {
            return Math.max(bottomY + 0.18D, topY + 1.0D - depthFromSurface);
        }

        double surfacedFeetY() {
            return topY + 1.0D - 0.63D;
        }
    }

    /**
     * Only samples loaded blocks. Bounded height scan supports ponds/rivers;
     * very deep ocean columns can be handled separately in a future update.
     */
    private WaterColumn findWaterColumn(BlockPos pos) {
        Level level = this.level();
        if (!isLoaded(level, pos)) return null;

        int anyWaterY = Integer.MIN_VALUE;
        // Find water even if the animal's feet/eye are at the waterline.
        for (int dy = 3; dy >= -3; dy--) {
            int y = pos.getY() + dy;
            if (level.getFluidState(new BlockPos(pos.getX(), y, pos.getZ()))
                    .is(FluidTags.WATER)) {
                anyWaterY = y;
                break;
            }
        }
        if (anyWaterY == Integer.MIN_VALUE) return null;

        int top = anyWaterY;
        for (int i = 0; i < 12; i++) {
            int next = top + 1;
            if (!level.getFluidState(new BlockPos(pos.getX(), next, pos.getZ()))
                    .is(FluidTags.WATER)) break;
            top = next;
        }
        int bottom = anyWaterY;
        for (int i = 0; i < 12; i++) {
            int next = bottom - 1;
            if (!level.getFluidState(new BlockPos(pos.getX(), next, pos.getZ()))
                    .is(FluidTags.WATER)) break;
            bottom = next;
        }
        return new WaterColumn(bottom, top);
    }

    /**
     * Two-stage shore ambush: surface and approach the waterline, then make
     * a short physical lunge onto a nearby bank. Retaliation still takes
     * precedence because it uses a separate target and higher-priority goal.
     */
    private static final class AmbushHuntGoal extends Goal {
        private static final double DETECTION_DISTANCE = 12.0D;
        private final AlligatorEntity alligator;
        // Allow time to surface and clear a bank before abandoning defense.
        // Separate acquisition (3 blocks) from disengagement to avoid flicker.
        private static final int TERRITORIAL_MAX_TICKS = 280; // 14 seconds
        private static final int TERRITORIAL_UNSEEN_TICKS = 60; // 3 seconds
        private static final double TERRITORIAL_BREAK_DISTANCE_SQR = 100.0D;
        private static final double TERRITORIAL_RADIUS_SQR = 144.0D;
        private final boolean territorial;
        private Vec3 territoryOrigin = Vec3.ZERO;
        private int unseenTicks;
        private LivingEntity prey;
        private boolean landPrey;
        private int huntTicks;
        private int repathTicks;
        private int biteCooldown;
        private boolean lunging;

        private AmbushHuntGoal(AlligatorEntity alligator, boolean territorial) {
            this.alligator = alligator;
            this.territorial = territorial;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.territorial) return this.findTerritorialPlayer();
            if (!this.alligator.isInWater() || this.alligator.isPassenger()
                    || this.alligator.getTarget() != null
                    || !this.alligator.submergedPhase
                    || this.alligator.habitatTicks < 40
                    || this.alligator.huntCooldownTicks > 0) return false;

            WaterColumn water = this.alligator.findWaterColumn(this.alligator.blockPosition());
            if (water == null || water.depth() < 2) return false;

            if (this.alligator.getRandom().nextInt(12) != 0) return false;
            AABB search = this.alligator.getBoundingBox().inflate(
                    DETECTION_DISTANCE, 4.0D, DETECTION_DISTANCE);
            List<LivingEntity> nearby = this.alligator.level().getEntitiesOfClass(
                    LivingEntity.class, search,
                    this.alligator::isValidShorePrey);
            this.prey = null;
            double bestDistance = DETECTION_DISTANCE * DETECTION_DISTANCE;
            for (LivingEntity candidate : nearby) {
                double distance = this.alligator.distanceToSqr(candidate);
                if (distance < bestDistance) {
                    this.prey = candidate;
                    bestDistance = distance;
                }
            }
            return this.prey != null;
        }

        private boolean findTerritorialPlayer() {
            if (this.alligator.isPassenger() || this.alligator.getTarget() != null
                    || this.alligator.returnToWaterAfterHunt
                    || this.alligator.territorialCooldownTicks > 0) return false;
            this.prey = null;
            double closest = 3.0D * 3.0D;
            for (Player player : this.alligator.level().getEntitiesOfClass(
                    Player.class, this.alligator.getBoundingBox().inflate(3.0D),
                    this.alligator::isTerritorialPlayer)) {
                double distance = this.alligator.distanceToSqr(player);
                if (distance <= closest && this.alligator.hasLineOfSight(player)) {
                    closest = distance;
                    this.prey = player;
                }
            }
            return this.prey != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return this.territorial;
        }

        @Override
        public void start() {
            this.territoryOrigin = this.alligator.position();
            this.unseenTicks = 0;
            this.huntTicks = 0;
            this.repathTicks = 0;
            this.biteCooldown = 0;
            this.lunging = false;
            this.landPrey = this.prey != null && !this.prey.isInWater();
            this.alligator.hunting = true;
            this.alligator.huntingLunge = false;
            this.alligator.huntingShore = this.landPrey;
            this.alligator.getNavigation().stop();
        }

        @Override
        public boolean canContinueToUse() {
            if (this.territorial) {
                return this.prey instanceof Player player
                        && this.alligator.isTerritorialPlayer(player)
                        && this.alligator.getTarget() == null
                        && !this.alligator.isPassenger()
                        && this.huntTicks < TERRITORIAL_MAX_TICKS
                        && this.unseenTicks < TERRITORIAL_UNSEEN_TICKS
                        && this.alligator.distanceToSqr(player) <= TERRITORIAL_BREAK_DISTANCE_SQR
                        && this.alligator.position().distanceToSqr(this.territoryOrigin) <= TERRITORIAL_RADIUS_SQR
                        && player.position().distanceToSqr(this.territoryOrigin) <= TERRITORIAL_RADIUS_SQR;
            }
            if (this.prey == null || !this.prey.isAlive()
                    || this.alligator.getTarget() != null
                    || this.huntTicks >= 220
                    || this.alligator.distanceToSqr(this.prey) > 15.0D * 15.0D) {
                return false;
            }
            // Never chase a chicken indefinitely across the landscape.
            return this.huntTicks % 20 != 0 || this.alligator.isValidShorePrey(this.prey);
        }

        @Override
        public void tick() {
            if (this.prey == null) return;
            this.huntTicks++;
            if (this.territorial) {
                this.unseenTicks = this.alligator.hasLineOfSight(this.prey)
                        ? 0 : this.unseenTicks + 1;
            }
            if (this.biteCooldown > 0) this.biteCooldown--;
            if (this.repathTicks > 0) this.repathTicks--;

            this.landPrey = !this.prey.isInWater();
            this.alligator.huntingShore = this.landPrey;
            this.alligator.getLookControl().setLookAt(this.prey, 35.0F, 30.0F);
            double distanceSqr = this.alligator.distanceToSqr(this.prey);

            // Do not launch from 2 blocks below the waterline. First ascend
            // and swim toward the nearest useful shore-side water column.
            boolean atSurface = this.isReadyToLeaveWater();
            if (!this.lunging && atSurface
                    && (distanceSqr < 4.0D * 4.0D || this.huntTicks > 95)) {
                this.beginLunge();
            }

            if (this.repathTicks <= 0) {
                this.repathTicks = this.lunging ? 5 : 12;
                if (this.landPrey && this.alligator.isInWater() && !this.lunging) {
                    Vec3 staging = this.findShoreApproach();
                    if (staging != null) {
                        this.alligator.getNavigation().moveTo(
                                staging.x, staging.y, staging.z, 0.96D);
                    } else {
                        this.alligator.getNavigation().moveTo(this.prey, 0.82D);
                    }
                } else {
                    this.alligator.getNavigation().moveTo(this.prey,
                            this.lunging ? 1.35D : 0.72D);
                }
            }

            // If the edge is one block high, a modest swimming hop can help
            // complete the bank exit, but only while pressing against terrain
            // very near the prey. It does not bypass collision or jump cliffs.
            if (this.landPrey && this.lunging && this.alligator.isInWater()
                    && this.alligator.horizontalCollision
                    && this.alligator.distanceToSqr(this.prey) < 3.8D * 3.8D
                    && this.prey.getY() > this.alligator.getY() + 0.2D) {
                Vec3 motion = this.alligator.getDeltaMovement();
                this.alligator.setDeltaMovement(motion.x,
                        Math.max(motion.y, 0.14D), motion.z);
            }

            double reach = this.alligator.getBbWidth() * 0.65D
                    + this.prey.getBbWidth() * 0.5D + 0.55D;
            if (this.lunging && distanceSqr <= reach * reach
                    && this.biteCooldown == 0
                    && this.alligator.hasLineOfSight(this.prey)) {
                this.alligator.doHurtTarget(this.prey);
                this.biteCooldown = 30;
            }
        }

        private boolean isReadyToLeaveWater() {
            if (!this.landPrey || !this.alligator.isInWater()) return true;
            WaterColumn water = this.alligator.findWaterColumn(this.alligator.blockPosition());
            return water == null || this.alligator.getY() >= water.surfacedFeetY() - 0.4D;
        }

        /**
         * Pick a surface-water approach position within three blocks of prey,
         * so the pathfinder need not plan one long jump from the deep pond
         * directly onto dry land. The point must be in loaded water and near
         * the prey's elevation. Only evaluated once per 12 pathfinding ticks.
         */
        private Vec3 findShoreApproach() {
            BlockPos preyPos = this.prey.blockPosition();
            Level level = this.alligator.level();
            Vec3 best = null;
            double bestScore = Double.MAX_VALUE;
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    double preyDistanceSq = dx * dx + dz * dz;
                    if (preyDistanceSq < 1.0D || preyDistanceSq > 12.0D) continue;
                    BlockPos sample = preyPos.offset(dx, 0, dz);
                    if (!isLoaded(level, sample)) continue;
                    WaterColumn col = this.alligator.findWaterColumn(sample);
                    if (col == null) continue;
                    double y = col.surfacedFeetY();
                    if (Math.abs(y - this.prey.getY()) > 1.5D) continue;
                    BlockPos waterPos = BlockPos.containing(
                            sample.getX() + 0.5D, y, sample.getZ() + 0.5D);
                    if (!level.getFluidState(waterPos).is(FluidTags.WATER)
                            || !level.getBlockState(waterPos)
                                    .getCollisionShape(level, waterPos).isEmpty()) continue;

                    Vec3 candidate = new Vec3(sample.getX() + 0.5D, y,
                            sample.getZ() + 0.5D);
                    double score = preyDistanceSq
                            + this.alligator.position().distanceToSqr(candidate) * 0.12D;
                    if (score < bestScore) {
                        bestScore = score;
                        best = candidate;
                    }
                }
            }
            return best;
        }

        private void beginLunge() {
            this.lunging = true;
            this.repathTicks = 0;
            this.alligator.huntingLunge = true;
            Vec3 delta = this.prey.position().subtract(this.alligator.position());
            double length = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
            if (length > 0.001D) {
                Vec3 previous = this.alligator.getDeltaMovement();
                double upward = this.landPrey
                        && this.prey.getY() > this.alligator.getY() + 0.25D
                        ? 0.17D : 0.035D;
                this.alligator.setDeltaMovement(
                        previous.x + delta.x / length * 0.26D,
                        Math.max(previous.y, upward),
                        previous.z + delta.z / length * 0.26D);
            }
        }

        @Override
        public void stop() {
            this.alligator.getNavigation().stop();
            this.alligator.hunting = false;
            this.alligator.huntingLunge = false;
            this.alligator.huntingShore = false;
            if (!this.alligator.isInWater()) {
                this.alligator.returnToWaterAfterHunt = true;
            }
            if (this.territorial) {
                this.alligator.territorialCooldownTicks = 100; // 5 seconds to retreat
            } else {
                this.alligator.huntCooldownTicks = 260
                        + this.alligator.getRandom().nextInt(240);
            }
            if (this.alligator.isInWater()) {
                this.alligator.beginSubmergedPhase();
            }
            this.prey = null;
        }
    }

    /**
     * Water roaming now picks underwater destinations, not random surface
     * points. This goal does not interfere with shoreline transitions or combat.
     */
    private static final class WaterRoamGoal extends Goal {
        private final AlligatorEntity alligator;
        private Vec3 destination;
        private boolean plannedSubmerged;
        private int ticks;

        private WaterRoamGoal(AlligatorEntity alligator) {
            this.alligator = alligator;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!alligator.isInWater() || alligator.getTarget() != null
                    || alligator.hunting || alligator.leavingForShore
                    || alligator.getRandom().nextInt(38) != 0) return false;

            this.destination = null;
            this.plannedSubmerged = alligator.submergedPhase;
            BlockPos origin = alligator.blockPosition();
            Level level = alligator.level();

            // First find a suitable 2+-deep water column within 9 blocks.
            for (int i = 0; i < 25; i++) {
                int dx = alligator.getRandom().nextInt(19) - 9;
                int dz = alligator.getRandom().nextInt(19) - 9;
                if (dx * dx + dz * dz < 9) continue;
                BlockPos test = origin.offset(dx, 0, dz);
                if (!isLoaded(level, test)) continue;

                WaterColumn col = alligator.findWaterColumn(test);
                if (col == null || col.depth() < 2) continue;

                double y = this.plannedSubmerged
                        ? col.submergedFeetY(alligator.lurkingDepth)
                        : col.surfacedFeetY();
                BlockPos targetBlock = BlockPos.containing(test.getX() + 0.5D,
                        y, test.getZ() + 0.5D);
                if (!level.getFluidState(targetBlock).is(FluidTags.WATER)
                        || !level.getBlockState(targetBlock)
                                .getCollisionShape(level, targetBlock).isEmpty()) continue;
                this.destination = new Vec3(test.getX() + 0.5D, y,
                        test.getZ() + 0.5D);
                return true;
            }
            return false;
        }

        @Override
        public void start() {
            this.ticks = 0;
            if (this.destination != null) {
                this.alligator.getNavigation().moveTo(this.destination.x,
                        this.destination.y, this.destination.z, 0.85D);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return ++this.ticks < 180
                    && this.alligator.isInWater()
                    && this.alligator.getTarget() == null
                    && this.alligator.submergedPhase == this.plannedSubmerged
                    && !this.alligator.getNavigation().isDone();
        }

        @Override
        public void stop() {
            this.alligator.getNavigation().stop();
            this.destination = null;
        }
    }

    /** Preserve vanilla 3D swim wandering in water that is too shallow to lurk. */
    private static final class ShallowWaterRoamGoal extends RandomSwimmingGoal {
        private final AlligatorEntity alligator;

        private ShallowWaterRoamGoal(AlligatorEntity alligator) {
            super(alligator, 1.0D, 45);
            this.alligator = alligator;
        }

        private boolean inShallowWater() {
            WaterColumn column = this.alligator.findWaterColumn(this.alligator.blockPosition());
            return column == null || column.depth() < 2;
        }

        @Override
        public boolean canUse() {
            return this.alligator.isInWater()
                    && this.alligator.getTarget() == null
                    && this.inShallowWater()
                    && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return this.alligator.isInWater()
                    && this.alligator.getTarget() == null
                    && this.inShallowWater()
                    && super.canContinueToUse();
        }
    }

    /** Walk on land without selecting new land-wandering paths while submerged. */
    private static final class LandRoamGoal extends RandomStrollGoal {
        private final AlligatorEntity alligator;

        private LandRoamGoal(AlligatorEntity alligator) {
            super(alligator, 0.75, 85);
            this.alligator = alligator;
        }

        @Override
        public boolean canUse() {
            return !this.alligator.isInWater()
                    && this.alligator.getTarget() == null
                    && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !this.alligator.isInWater()
                    && this.alligator.getTarget() == null
                    && super.canContinueToUse();
        }
    }

    /**
     * A brief motionless bask just after a voluntary bank exit. This goal
     * holds the MOVE flag so ordinary land wandering cannot immediately send
     * the animal back into the pond. LOOK is deliberately free.
     */
    private static final class BaskingGoal extends Goal {
        private final AlligatorEntity alligator;

        private BaskingGoal(AlligatorEntity alligator) {
            this.alligator = alligator;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !this.alligator.isInWater()
                    && this.alligator.onGround()
                    && this.alligator.baskingStillTicks > 0
                    && this.alligator.getTarget() == null
                    && !this.alligator.hunting;
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse();
        }

        @Override
        public void start() {
            this.alligator.getNavigation().stop();
        }
    }

    /**
     * Voluntary visits use the same two-stage strategy that fixed ambush
     * hunting: reach a water column adjacent to dry ground, then climb out.
     * Surface correction in travel() remains active throughout the attempt.
     * No teleporting, noclip, or permanently forced water avoidance.
     */
    private static final class ShoreTransitionGoal extends Goal {
        // This goal now ticks every game tick; retain the previous attempt duration.
        private static final int EXIT_TIMEOUT_TICKS = 460;
        private final AlligatorEntity alligator;
        private BlockPos destination;
        private ShoreExit exit;
        private boolean toWater;
        private boolean finalApproach;
        private int activeTicks;
        private int repathTicks;

        private record ShoreExit(BlockPos landFeet, BlockPos landingFeet, Vec3 surfaceWater) { }

        private ShoreTransitionGoal(AlligatorEntity alligator) {
            this.alligator = alligator;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (this.alligator.getTarget() != null || this.alligator.isPassenger()
                    || this.alligator.hunting) return false;

            this.toWater = !this.alligator.isInWater();
            this.destination = null;
            this.exit = null;

            if (!this.toWater) {
                // Usually stay aquatic; about 30 seconds of uninterrupted
                // water time before considering a trip, then try periodically.
                if (this.alligator.habitatTicks < 600
                        || this.alligator.shoreRetryCooldownTicks > 0
                        || this.alligator.getRandom().nextInt(85) != 0) return false;
                this.exit = this.findAccessibleExit();
                if (this.exit == null) {
                    this.alligator.shoreRetryCooldownTicks = 140;
                }
                return this.exit != null;
            }

            // A normal voluntary visit lasts longer than a post-hunt return.
            if (this.alligator.baskingTicks > 0
                    && !this.alligator.returnToWaterAfterHunt) return false;
            if (this.alligator.returnToWaterAfterHunt) {
                if (this.alligator.getRandom().nextInt(8) != 0) return false;
            } else if (this.alligator.habitatTicks < 180
                    || this.alligator.getRandom().nextInt(55) != 0) return false;

            this.destination = this.findNearbyWater();
            return this.destination != null;
        }

        @Override
        public void start() {
            this.activeTicks = 0;
            this.repathTicks = 0;
            this.finalApproach = false;
            this.alligator.leavingForShore = !this.toWater;
            this.alligator.getNavigation().stop();
            this.requestPath();
        }

        @Override
        public boolean canContinueToUse() {
            if (this.alligator.getTarget() != null || this.alligator.hunting
                    || this.alligator.isPassenger()
                    || this.activeTicks >= EXIT_TIMEOUT_TICKS) return false;
            if (this.toWater) return !this.alligator.isInWater();
            // Touching the bank lip is not a completed exit. Keep walking until
            // the whole body reaches the inland landing spot before basking.
            return this.exit != null && !this.hasReachedLand();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private boolean hasReachedLand() {
            if (this.exit == null || this.alligator.isInWater()
                    || !this.alligator.onGround()) return false;
            BlockPos landing = this.exit.landingFeet();
            double dx = landing.getX() + 0.5D - this.alligator.getX();
            double dz = landing.getZ() + 0.5D - this.alligator.getZ();
            return dx * dx + dz * dz <= 0.4D * 0.4D
                    && Math.abs(this.alligator.getY() - landing.getY()) < 0.25D;
        }

        @Override
        public void tick() {
            this.activeTicks++;
            if (this.repathTicks > 0) this.repathTicks--;

            if (this.toWater) {
                if (this.repathTicks <= 0) this.requestPath();
                return;
            }
            if (this.exit == null) return;

            Vec3 staging = this.exit.surfaceWater();
            if (!this.finalApproach) {
                double dx = this.alligator.getX() - staging.x;
                double dz = this.alligator.getZ() - staging.z;
                if (dx * dx + dz * dz <= 2.3D * 2.3D
                        && this.alligator.getY() >= staging.y - 0.65D) {
                    this.finalApproach = true;
                    this.repathTicks = 0;
                }
            }

            if (this.repathTicks <= 0) this.requestPath();
            if (!this.finalApproach) return;

            // Navigation may declare a wide mob "close enough" at the lip.
            // Continue steering to the inland point until our stricter arrival check.
            BlockPos landing = this.exit.landingFeet();
            this.alligator.getMoveControl().setWantedPosition(
                    landing.getX() + 0.5D, landing.getY(), landing.getZ() + 0.5D, 1.1D);
            if (!this.alligator.isInWater()) return;

            // A short, stronger hop at the final bank lip. The previous
            // small impulse made the alligator bob against one-block edges.
            // Wait until near the bank so the hop is not spent in open water.
            // Vanilla collisions still prevent climbing steep cliffs.
            BlockPos land = this.exit.landFeet();
            double dx = land.getX() + 0.5D - this.alligator.getX();
            double dz = land.getZ() + 0.5D - this.alligator.getZ();
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance > 0.01D && distance < 1.75D
                    && this.alligator.getY() >= staging.y - 0.55D
                    && land.getY() > this.alligator.getY() - 0.35D
                    && this.alligator.shoreHopTicks == 0
                    && this.alligator.horizontalCollision
                    && this.alligator.getDeltaMovement().y <= 0.06D) {
                // Temporarily suspend depth correction, so it cannot pull the
                // body down before the hitbox has crossed the bank's collision face.
                this.alligator.shoreHopTicks = 12;
                Vec3 old = this.alligator.getDeltaMovement();
                this.alligator.setDeltaMovement(
                        old.x + dx / distance * 0.25D,
                        Math.max(old.y, 0.30D),
                        old.z + dz / distance * 0.25D);
            }
        }

        private void requestPath() {
            this.repathTicks = 30;
            if (this.toWater) {
                if (this.destination != null) {
                    BlockPos p = this.destination;
                    this.alligator.getNavigation().moveTo(
                            p.getX() + 0.5D, p.getY(), p.getZ() + 0.5D, 1.05D);
                }
            } else if (this.exit != null) {
                if (!this.finalApproach) {
                    Vec3 p = this.exit.surfaceWater();
                    this.alligator.getNavigation().moveTo(p.x, p.y, p.z, 0.95D);
                } else {
                    BlockPos p = this.exit.landingFeet();
                    this.alligator.getNavigation().moveTo(
                            p.getX() + 0.5D, p.getY(), p.getZ() + 0.5D, 1.1D);
                }
            }
        }

        @Override
        public void stop() {
            boolean reachedLand = !this.toWater
                    && this.hasReachedLand()
                    && !this.alligator.hunting
                    && this.alligator.getTarget() == null;
            this.alligator.getNavigation().stop();
            this.alligator.leavingForShore = false;
            this.alligator.shoreHopTicks = 0;

            if (!this.toWater) {
                if (reachedLand) {
                    // Rest on the bank 5-10 s; then allow ordinary land
                    // wandering for the remainder of this voluntary visit.
                    this.alligator.baskingTicks = 400
                            + this.alligator.getRandom().nextInt(350);
                    this.alligator.baskingStillTicks = 100
                            + this.alligator.getRandom().nextInt(100);
                    this.alligator.shoreRetryCooldownTicks = 400;
                } else {
                    // Avoid getting trapped in a loop against an unusable edge.
                    this.alligator.shoreRetryCooldownTicks = 180
                            + this.alligator.getRandom().nextInt(180);
                }
            }
            this.destination = null;
            this.exit = null;
        }

        /**
         * Sample nearby dry columns and insist on adjacent surface water of
         * almost the same height. The random terrain-target search used by
         * v0.4.1 often picked land that a swimming animal couldn't access.
         * Check only loaded chunks, with a capped search cost.
         */
        private ShoreExit findAccessibleExit() {
            Level level = this.alligator.level();
            BlockPos origin = this.alligator.blockPosition();
            ShoreExit best = null;
            double bestScore = Double.MAX_VALUE;
            for (int i = 0; i < 200; i++) {
                int dx = this.alligator.getRandom().nextInt(31) - 15;
                int dz = this.alligator.getRandom().nextInt(31) - 15;
                if (dx * dx + dz * dz < 9) continue;
                BlockPos column = origin.offset(dx, 0, dz);
                if (!isLoaded(level, column)) continue;
                BlockPos land = level.getHeightmapPos(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
                if (Math.abs(land.getY() - origin.getY()) > 7) continue;
                if (isBlockedStandingSpot(level, land)) continue;

                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    BlockPos wet = land.relative(direction).below();
                    if (!isLoaded(level, wet)) continue;
                    WaterColumn water = this.alligator.findWaterColumn(wet);
                    if (water == null) continue;
                    Vec3 staging = new Vec3(wet.getX() + 0.5D,
                            water.surfacedFeetY(), wet.getZ() + 0.5D);
                    // Exclude cliffs and water lying far below the bank.
                    double step = land.getY() - staging.y;
                    if (step < -0.65D || step > 1.35D) continue;
                    BlockPos waterFeet = BlockPos.containing(staging.x,
                            staging.y, staging.z);
                    if (!level.getFluidState(waterFeet).is(FluidTags.WATER)) continue;

                    // Aim a full block beyond the first dry block. A wide
                    // hitbox must have room to stand and bask clear of the water.
                    BlockPos landing = land.relative(direction.getOpposite());
                    if (!this.isSafeLandingSpot(level, landing)) continue;
                    AABB passage = this.standingBox(land).minmax(this.standingBox(landing));
                    if (!isLoaded(level, BlockPos.containing(passage.minX, passage.minY, passage.minZ))
                            || !isLoaded(level, BlockPos.containing(passage.maxX, passage.minY, passage.maxZ))
                            || !level.noCollision(this.alligator, passage)) continue;

                    double score = this.alligator.position().distanceToSqr(staging)
                            + this.alligator.getRandom().nextDouble() * 4.0D;
                    if (score < bestScore) {
                        bestScore = score;
                        best = new ShoreExit(land.immutable(), landing.immutable(), staging);
                    }
                }
            }
            return best;
        }

        private AABB standingBox(BlockPos feet) {
            double halfWidth = this.alligator.getBbWidth() * 0.5D;
            return new AABB(feet.getX() + 0.5D - halfWidth, feet.getY(),
                    feet.getZ() + 0.5D - halfWidth,
                    feet.getX() + 0.5D + halfWidth,
                    feet.getY() + this.alligator.getBbHeight(),
                    feet.getZ() + 0.5D + halfWidth);
        }

        private boolean isSafeLandingSpot(Level level, BlockPos feet) {
            AABB body = this.standingBox(feet);
            int minX = (int) Math.floor(body.minX + 0.001D);
            int maxX = (int) Math.floor(body.maxX - 0.001D);
            int minZ = (int) Math.floor(body.minZ + 0.001D);
            int maxZ = (int) Math.floor(body.maxZ - 0.001D);
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos p = new BlockPos(x, feet.getY(), z);
                    if (!isLoaded(level, p) || this.isBlockedStandingSpot(level, p)
                            || !level.getBlockState(p.below())
                                    .isFaceSturdy(level, p.below(), Direction.UP)) return false;
                }
            }
            return level.noCollision(this.alligator, body);
        }

        private boolean isBlockedStandingSpot(Level level, BlockPos land) {
            BlockPos ground = land.below();
            if (!level.getFluidState(land).isEmpty()
                    || !level.getFluidState(land.above()).isEmpty()
                    || !level.getFluidState(ground).isEmpty()) return true;
            return !level.getBlockState(land).getCollisionShape(level, land).isEmpty()
                    || !level.getBlockState(land.above())
                            .getCollisionShape(level, land.above()).isEmpty()
                    || level.getBlockState(ground)
                            .getCollisionShape(level, ground).isEmpty();
        }

        /** Existing land-to-water search retained for post-hunt recovery. */
        private BlockPos findNearbyWater() {
            BlockPos origin = this.alligator.blockPosition();
            BlockPos closest = null;
            double bestDistanceSq = Double.MAX_VALUE;
            Level level = this.alligator.level();
            for (int i = 0; i < 90; i++) {
                int dx = this.alligator.getRandom().nextInt(21) - 10;
                int dz = this.alligator.getRandom().nextInt(21) - 10;
                if (dx * dx + dz * dz < 4) continue;
                BlockPos column = origin.offset(dx, 0, dz);
                if (!isLoaded(level, column)) continue;
                WaterColumn water = this.alligator.findWaterColumn(column);
                if (water == null) continue;
                if (Math.abs(water.surfacedFeetY() - this.alligator.getY()) > 4.0D)
                    continue;
                BlockPos target = BlockPos.containing(
                        column.getX() + 0.5D, water.surfacedFeetY(),
                        column.getZ() + 0.5D);
                if (!level.getFluidState(target).is(FluidTags.WATER)) continue;
                double distanceSq = this.alligator.position().distanceToSqr(
                        new Vec3(target.getX() + 0.5D, target.getY(),
                                target.getZ() + 0.5D));
                if (distanceSq < bestDistanceSq) {
                    bestDistanceSq = distanceSq;
                    closest = target.immutable();
                }
            }
            return closest;
        }
    }
}
