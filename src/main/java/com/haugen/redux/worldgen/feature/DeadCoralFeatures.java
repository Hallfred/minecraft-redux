package com.haugen.redux.worldgen.feature;

import com.haugen.redux.MinecraftRedux;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BaseCoralWallFanBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.CoralClawFeature;
import net.minecraft.world.level.levelgen.feature.CoralMushroomFeature;
import net.minecraft.world.level.levelgen.feature.CoralTreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class DeadCoralFeatures {
    private record Coral(Block skeleton, Block fan, Block wallFan) {}

    private static final Map<Block, Coral> DEAD = Map.of(
            Blocks.BRAIN_CORAL_BLOCK, new Coral(Blocks.DEAD_BRAIN_CORAL_BLOCK, Blocks.DEAD_BRAIN_CORAL_FAN, Blocks.DEAD_BRAIN_CORAL_WALL_FAN),
            Blocks.BUBBLE_CORAL_BLOCK, new Coral(Blocks.DEAD_BUBBLE_CORAL_BLOCK, Blocks.DEAD_BUBBLE_CORAL_FAN, Blocks.DEAD_BUBBLE_CORAL_WALL_FAN),
            Blocks.FIRE_CORAL_BLOCK, new Coral(Blocks.DEAD_FIRE_CORAL_BLOCK, Blocks.DEAD_FIRE_CORAL_FAN, Blocks.DEAD_FIRE_CORAL_WALL_FAN),
            Blocks.HORN_CORAL_BLOCK, new Coral(Blocks.DEAD_HORN_CORAL_BLOCK, Blocks.DEAD_HORN_CORAL_FAN, Blocks.DEAD_HORN_CORAL_WALL_FAN),
            Blocks.TUBE_CORAL_BLOCK, new Coral(Blocks.DEAD_TUBE_CORAL_BLOCK, Blocks.DEAD_TUBE_CORAL_FAN, Blocks.DEAD_TUBE_CORAL_WALL_FAN));

    private DeadCoralFeatures() {}

    public static void register() {
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("dead_coral_tree"), new CoralTreeFeature(NoneFeatureConfiguration.CODEC) {
            @Override protected boolean placeCoralBlock(LevelAccessor level, RandomSource random, BlockPos pos, BlockState state) {
                return placeDeadCoral(level, random, pos, state);
            }
        });
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("dead_coral_claw"), new CoralClawFeature(NoneFeatureConfiguration.CODEC) {
            @Override protected boolean placeCoralBlock(LevelAccessor level, RandomSource random, BlockPos pos, BlockState state) {
                return placeDeadCoral(level, random, pos, state);
            }
        });
        Registry.register(BuiltInRegistries.FEATURE, MinecraftRedux.id("dead_coral_mushroom"), new CoralMushroomFeature(NoneFeatureConfiguration.CODEC) {
            @Override protected boolean placeCoralBlock(LevelAccessor level, RandomSource random, BlockPos pos, BlockState state) {
                return placeDeadCoral(level, random, pos, state);
            }
        });
    }

    private static boolean placeDeadCoral(LevelAccessor level, RandomSource random, BlockPos pos, BlockState state) {
        Coral coral = DEAD.get(state.getBlock());
        if (coral == null || !level.getBlockState(pos.above()).is(Blocks.WATER)) return false;
        BlockState existing = level.getBlockState(pos);
        if ((!existing.is(Blocks.WATER) && !existing.is(coral.fan()) && !existing.is(coral.wallFan()))
                || !level.getFluidState(pos).isSource()
                || level instanceof WorldGenLevel world && !world.ensureCanWrite(pos)
                || !level.setBlock(pos, coral.skeleton().defaultBlockState(), Block.UPDATE_CLIENTS)) return false;

        if (random.nextFloat() < 0.18F && inWater(level, pos.above())) {
            level.setBlock(pos.above(), coral.fan().defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true), Block.UPDATE_CLIENTS);
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos neighbor = pos.relative(side);
            if (random.nextFloat() < 0.15F && inWater(level, neighbor)) {
                level.setBlock(neighbor, coral.wallFan().defaultBlockState()
                        .setValue(BaseCoralWallFanBlock.FACING, side)
                        .setValue(BlockStateProperties.WATERLOGGED, true), Block.UPDATE_CLIENTS);
            }
        }
        return true;
    }

    private static boolean inWater(LevelAccessor level, BlockPos pos) {
        return (!(level instanceof WorldGenLevel world) || world.ensureCanWrite(pos))
                && level.getBlockState(pos).is(Blocks.WATER) && level.getFluidState(pos).isSource();
    }
}
