package com.haugen.redux.worldgen;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Branch-supported crown clusters, inspired by fancy oak forks and the giant jungle's bending limbs. */
final class AncientOakTree {
    private final WorldGenLevel level;
    private final BlockPos origin;
    private final RandomSource random;
    private final Map<BlockPos, BlockState> wood = new LinkedHashMap<>();
    private final Set<BlockPos> leaves = new HashSet<>();
    private final int height;
    private final double heading;
    private record Limb(BlockPos tip, BlockPos fork) {}

    private AncientOakTree(WorldGenLevel level, BlockPos origin, RandomSource random) {
        this.level = level;
        this.origin = origin;
        this.random = random;
        height = 27 + random.nextInt(12);
        heading = random.nextDouble() * Math.PI * 2;
    }

    static void place(WorldGenLevel level, BlockPos origin, RandomSource random) {
        new AncientOakTree(level, origin, random).place();
    }

    private void place() {
        if (origin.getY() + height + 6 >= level.getMaxBuildHeight() || !level.getFluidState(origin).isEmpty()) return;
        trunk();
        if (!foundations()) return;
        limbs();
        roots();
        // Plan the complete woody skeleton before writing, so an obstructed branch cannot
        // leave a half-built trunk or overwrite a structure at the crown's edge.
        for (var pos : wood.keySet()) {
            var state = level.getBlockState(pos);
            if (protectedPosition(pos) || !state.getFluidState().isEmpty() || !(replaceable(state)
                    || pos.getY() <= origin.getY() + 3 && soil(state))) return;
        }
        leaves.removeIf(pos -> wood.containsKey(pos) || protectedPosition(pos)
                || !level.getFluidState(pos).isEmpty() || !replaceable(level.getBlockState(pos)));
        var distances = leafDistances();
        wood.forEach((pos, state) -> {
            var previous = level.getBlockState(pos);
            if (previous.getBlock() instanceof DoublePlantBlock && previous.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER
                    && level.getBlockState(pos.above()).is(previous.getBlock()))
                level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        });
        distances.forEach((pos, distance) -> level.setBlock(pos, Blocks.OAK_LEAVES.defaultBlockState()
                .setValue(LeavesBlock.PERSISTENT, false).setValue(LeavesBlock.DISTANCE, distance), Block.UPDATE_CLIENTS));
    }

    private BlockPos center(int y) {
        double lean = 1.8 * Math.pow(y / (double)height, 1.6);
        return origin.offset((int)Math.round(Math.cos(heading) * lean), y, (int)Math.round(Math.sin(heading) * lean));
    }

    private void trunk() {
        for (int y = 0; y <= height; y++) {
            double taper = y / (double)height;
            double rx = 1.85 - 1.1 * taper, rz = 1.55 - 0.85 * taper;
            var center = center(y);
            if (y > 0) connect(center(y - 1), center);
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                double edge = 1 + 0.12 * Math.sin(y * 0.35 + x * 1.7 + z * 0.9 + heading);
                if (x * x / (rx * rx) + z * z / (rz * rz) <= edge) log(center.offset(x, 0, z), Direction.Axis.Y);
            }
        }
    }

    private boolean foundations() {
        for (var pos : Set.copyOf(wood.keySet())) {
            if (pos.getY() != origin.getY()) continue;
            var ground = LandscapeFeature.groundSurface(level, pos.getX(), pos.getZ());
            if (Math.abs(ground.getY() - origin.getY()) > 3 || !soil(level.getBlockState(ground.below()))
                    || !level.getFluidState(ground).isEmpty()) return false;
            for (int y = ground.getY(); y < origin.getY(); y++) log(pos.atY(y), Direction.Axis.Y);
        }
        return true;
    }

    private void limbs() {
        crown(center(height - 1), 4.2, 3.6, 3.8);
        int count = 5 + random.nextInt(3);
        for (int branch = 0; branch < count; branch++) {
            double angle = heading + branch * 2.3999632297 + (random.nextDouble() - 0.5) * 0.6;
            // An older, lower bough gives even short variants a deep, lopsided crown.
            int y = (int)(height * (branch == 0 ? 0.44 + random.nextDouble() * 0.05 : 0.54 + random.nextDouble() * 0.29));
            var start = center(y);
            double reach = 5.5 + random.nextDouble() * 2.0;
            double rise = 3 + random.nextDouble() * (branch == 0 ? 2 : 4);
            var limb = branch(start, angle, reach, rise, true);
            crown(limb.tip(), 3.2 + random.nextDouble(), 2.5 + random.nextDouble() * 1.2, 3 + random.nextDouble());
            if (branch % 2 == 0 || random.nextBoolean()) {
                double forkAngle = angle + (random.nextBoolean() ? 0.65 : -0.65);
                var fork = branch(limb.fork(), forkAngle, 2.5 + random.nextDouble(), 2 + random.nextDouble() * 2, false);
                crown(fork.tip(), 2.7 + random.nextDouble() * 0.7, 2.3 + random.nextDouble(), 2.8 + random.nextDouble() * 0.7);
            }
        }
        // Short weathered lower boughs break up the otherwise uninterrupted trunk.
        for (int stub = 0, countStubs = 1 + random.nextInt(3); stub < countStubs; stub++)
            branch(center(8 + random.nextInt(7)), heading + random.nextDouble() * Math.PI * 2, 2 + random.nextDouble(), 1.5, false);
    }

    private Limb branch(BlockPos start, double angle, double reach, double rise, boolean thick) {
        int steps = (int)Math.ceil(reach * 2);
        double bend = (random.nextBoolean() ? 1 : -1) * (0.4 + random.nextDouble() * 0.7);
        var previous = start;
        var fork = start;
        for (int step = 1; step <= steps; step++) {
            double t = step / (double)steps, bow = Math.sin(t * Math.PI);
            var next = start.offset((int)Math.round(Math.cos(angle) * reach * t - Math.sin(angle) * bend * bow),
                    (int)Math.round(rise * t + bow * 0.7),
                    (int)Math.round(Math.sin(angle) * reach * t + Math.cos(angle) * bend * bow));
            connect(previous, next);
            if (thick && t < 0.4) { connect(previous.below(), next.below()); connect(next, next.below()); }
            previous = next;
            if (step == steps / 2) fork = next;
        }
        return new Limb(previous, fork);
    }

    private void connect(BlockPos from, BlockPos to) {
        var current = from;
        log(current, Direction.Axis.Y);
        while (!current.equals(to)) {
            // Advancing one axis at a time gives every branch a face-connected wood path.
            Direction direction = current.getX() != to.getX() ? (current.getX() < to.getX() ? Direction.EAST : Direction.WEST)
                    : current.getZ() != to.getZ() ? (current.getZ() < to.getZ() ? Direction.SOUTH : Direction.NORTH)
                    : current.getY() < to.getY() ? Direction.UP : Direction.DOWN;
            current = current.relative(direction);
            log(current, direction.getAxis());
        }
    }

    private void crown(BlockPos center, double rx, double ry, double rz) {
        double phase = random.nextDouble() * Math.PI * 2;
        for (int x = -(int)Math.ceil(rx); x <= Math.ceil(rx); x++)
            for (int y = -(int)Math.ceil(ry); y <= Math.ceil(ry); y++)
                for (int z = -(int)Math.ceil(rz); z <= Math.ceil(rz); z++) {
                    double distance = x * x / (rx * rx) + y * y / (ry * ry) + z * z / (rz * rz);
                    double edge = 1 + 0.13 * Math.sin(x * 0.8 + y * 0.55 + phase) + 0.10 * Math.cos(z * 0.9 - y * 0.6 - phase);
                    var pos = center.offset(x, y, z);
                    if (distance <= edge && Math.abs(pos.getX() - origin.getX()) <= 15 && Math.abs(pos.getZ() - origin.getZ()) <= 15)
                        leaves.add(pos);
                }
    }

    private void roots() {
        int count = 5 + random.nextInt(3);
        for (int root = 0; root < count; root++) {
            double angle = heading + root * Math.PI * 2 / count + (random.nextDouble() - 0.5) * 0.45;
            int length = 4 + random.nextInt(4);
            int previousZ = origin.getZ(), previousTop = origin.getY() + 3;
            for (int step = 1; step <= length; step++) {
                int x = origin.getX() + (int)Math.round(Math.cos(angle) * step);
                int z = origin.getZ() + (int)Math.round(Math.sin(angle) * step);
                var ground = LandscapeFeature.groundSurface(level, x, z);
                if (Math.abs(ground.getY() - origin.getY()) > 4 || ground.getY() > previousTop + 1
                        || !soil(level.getBlockState(ground.below())) || !level.getFluidState(ground).isEmpty()) break;
                int top = Math.max(ground.getY(), origin.getY() + Math.max(0, 3 - step / 2));
                int bridge = Math.max(top, previousTop);
                if (!rootColumn(x, previousZ, bridge) || !rootColumn(x, z, bridge)) break;
                previousZ = z; previousTop = top;
            }
        }
    }

    private boolean rootColumn(int x, int z, int top) {
        var ground = LandscapeFeature.groundSurface(level, x, z);
        if (Math.abs(ground.getY() - origin.getY()) > 4 || ground.getY() > top + 1
                || !soil(level.getBlockState(ground.below())) || !level.getFluidState(ground).isEmpty() || protectedPosition(ground)) return false;
        for (int y = ground.getY(); y <= top; y++) log(ground.atY(y), Direction.Axis.Y);
        return true;
    }

    private Map<BlockPos, Integer> leafDistances() {
        var distances = new HashMap<BlockPos, Integer>();
        var queue = new ArrayDeque<BlockPos>();
        for (var log : wood.keySet()) for (var side : Direction.values()) {
            var pos = log.relative(side);
            if (leaves.contains(pos) && distances.putIfAbsent(pos, 1) == null) queue.add(pos);
        }
        while (!queue.isEmpty()) {
            var pos = queue.removeFirst();
            int next = distances.get(pos) + 1;
            if (next > 6) continue;
            for (var side : Direction.values()) {
                var neighbor = pos.relative(side);
                if (leaves.contains(neighbor) && distances.putIfAbsent(neighbor, next) == null) queue.add(neighbor);
            }
        }
        return distances;
    }

    private void log(BlockPos pos, Direction.Axis axis) {
        wood.putIfAbsent(pos, Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
    }

    private boolean protectedPosition(BlockPos pos) {
        return StructureClearance.blocksTreeOrigin(level, pos) || StructureClearance.blocksOrigin(level, pos);
    }

    private static boolean replaceable(BlockState state) {
        return state.isAir() || state.canBeReplaced() || state.is(BlockTags.LEAVES);
    }

    private static boolean soil(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.BASE_STONE_OVERWORLD);
    }
}
