package com.haugen.redux.entity;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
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
 * Redux alligator v0.3.1: amphibious navigation, submerged lurking,
 * shoreline transitions and the original defensive bite.
 */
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
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        this.goalSelector.addGoal(5, new ShoreTransitionGoal(this));
        this.goalSelector.addGoal(6, new WaterRoamGoal(this));
        this.goalSelector.addGoal(7, new ShallowWaterRoamGoal(this));
        this.goalSelector.addGoal(8, new LandRoamGoal(this));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        // Still attacks ONLY if hurt. No prey hunting in v0.3.
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) {
            boolean wet = this.isInWater();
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

            // Steering toward a water-column-relative depth keeps the alligator
            // *below* the surface when lurking, but lets it breathe visibly
            // between long dives. No teleportation or noclip.
            if (!this.level().isClientSide() && this.getTarget() == null
                    && !this.leavingForShore) {
                WaterColumn column = findWaterColumn(this.blockPosition());
                if (column != null && column.depth() >= 2) {
                    double desiredY = this.submergedPhase
                            ? column.submergedFeetY(this.lurkingDepth)
                            : column.surfacedFeetY();
                    double correction = Math.max(-0.025D, Math.min(0.025D,
                            (desiredY - this.getY()) * 0.026D));
                    Vec3 motion = this.getDeltaMovement();
                    double vertical = Math.max(-0.085D, Math.min(0.085D,
                            motion.y + correction));
                    this.setDeltaMovement(motion.x, vertical, motion.z);
                }
            }
        } else {
            super.travel(input);
        }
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
        if (!level.hasChunkAt(pos)) return null;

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
                    || alligator.leavingForShore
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
                if (!level.hasChunkAt(test)) continue;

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
     * Sometimes stroll into nearby water or crawl back up onto a nearby bank.
     * Movement is still planned by the amphibious navigation, not by teleporting.
     */
    private static final class ShoreTransitionGoal extends Goal {
        private final AlligatorEntity alligator;
        private BlockPos destination;
        private boolean waterDestination;

        private ShoreTransitionGoal(AlligatorEntity alligator) {
            this.alligator = alligator;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (this.alligator.getTarget() != null || this.alligator.isPassenger()) {
                return false;
            }
            boolean wet = this.alligator.isInWater();
            // On land it seeks water sooner; it lingers longer in water.
            if (this.alligator.habitatTicks < (wet ? 500 : 180)
                    || this.alligator.getRandom().nextInt(55) != 0) {
                return false;
            }

            this.waterDestination = !wet;
            this.destination = this.findBankDestination(this.waterDestination);
            return this.destination != null;
        }

        @Override
        public void start() {
            if (this.destination != null) {
                this.alligator.leavingForShore = !this.waterDestination;
                BlockPos p = this.destination;
                this.alligator.getNavigation().moveTo(
                        p.getX() + 0.5D, p.getY(), p.getZ() + 0.5D,
                        this.waterDestination ? 1.05D : 0.85D);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return this.alligator.getTarget() == null
                    && !this.alligator.getNavigation().isDone()
                    && this.alligator.isInWater() != this.waterDestination;
        }

        @Override
        public void stop() {
            this.alligator.getNavigation().stop();
            this.alligator.leavingForShore = false;
            this.destination = null;
        }

        private BlockPos findBankDestination(boolean water) {
            BlockPos origin = this.alligator.blockPosition();
            BlockPos closest = null;
            double bestDistanceSq = Double.MAX_VALUE;
            Level level = this.alligator.level();

            // Only inspect up to 64 candidate columns. Never force chunk loads.
            for (int i = 0; i < 64; i++) {
                int dx = this.alligator.getRandom().nextInt(21) - 10;
                int dz = this.alligator.getRandom().nextInt(21) - 10;
                if (dx * dx + dz * dz < 9) {
                    continue;
                }
                BlockPos column = origin.offset(dx, 0, dz);
                if (!level.hasChunkAt(column)) {
                    continue;
                }
                BlockPos surface = level.getHeightmapPos(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
                BlockPos candidate = water ? surface.below() : surface;
                if (Math.abs(candidate.getY() - origin.getY()) > 4) {
                    continue;
                }

                if (water) {
                    if (!level.getFluidState(candidate).is(FluidTags.WATER)) {
                        continue;
                    }
                } else {
                    if (!level.getFluidState(candidate).isEmpty()
                            || !level.getBlockState(candidate).isAir()
                            || level.getBlockState(candidate.below())
                                    .getCollisionShape(level, candidate.below()).isEmpty()
                            || !level.getFluidState(candidate.below()).isEmpty()) {
                        continue;
                    }
                }

                double distanceSq = candidate.distSqr(origin);
                if (distanceSq < bestDistanceSq) {
                    bestDistanceSq = distanceSq;
                    closest = candidate.immutable();
                }
            }
            return closest;
        }
    }
}
