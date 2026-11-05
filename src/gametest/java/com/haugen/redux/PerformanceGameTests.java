package com.haugen.redux;

import com.haugen.redux.entity.animation.AnimationChannel;
import com.haugen.redux.entity.animation.animator.Keyframe;
import com.haugen.redux.entity.animation.animator.context.ModelPartAnimationContext;
import com.haugen.redux.worldgen.CachedNoiseBiomeSource;
import com.haugen.redux.worldgen.LandscapeBiomes;
import com.haugen.redux.util.EntityQueries;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

import java.util.HashMap;

public class PerformanceGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void thresholdEntityQueriesStopEarlyAndPreserveFiltering(GameTestHelper helper) {
        for (int i = 0; i < 24; i++) {
            var pig = helper.spawn(EntityType.PIG, new BlockPos(2, 2, 2));
            pig.setNoAi(true);
        }
        var box = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(8);
        int[] examined = {0};
        helper.assertTrue(EntityQueries.hasAtLeast(helper.getLevel(), Pig.class, box, pig -> {
            examined[0]++;
            return true;
        }, 4), "Threshold query must find four pigs");
        helper.assertTrue(examined[0] == 4, "Threshold query must stop testing once it has enough matches");
        helper.assertTrue(!EntityQueries.hasAtLeast(helper.getLevel(), Pig.class, box, pig -> false, 1),
                "Rejected entities must not satisfy the threshold");
        int total = helper.getLevel().getEntitiesOfClass(Pig.class, box).size();
        helper.assertTrue(EntityQueries.hasAtLeast(helper.getLevel(), Pig.class, box, total)
                        && !EntityQueries.hasAtLeast(helper.getLevel(), Pig.class, box, total + 1),
                "Threshold results must agree with a full query at exact count boundaries");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void biomeCacheHandlesCollisionsEvictionAndExtremeCoordinates(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        Holder<Biome> plains = registry.getHolderOrThrow(Biomes.PLAINS);
        Holder<Biome> desert = registry.getHolderOrThrow(Biomes.DESERT);
        BiomeManager.NoiseBiomeSource source = (x, y, z) -> (y < 0 || y >= 4096) ? desert : plains;
        int[] calls = {0};
        var cache = new CachedNoiseBiomeSource((x, y, z) -> {
            calls[0]++;
            return source.getNoiseBiome(x, y, z);
        });
        helper.assertTrue(cache.getNoiseBiome(0, 0, 0) == plains, "First sample must match");
        for (int i = 0; i < 100; i++) cache.getNoiseBiome(0, 0, 0);
        helper.assertTrue(calls[0] == 1, "Repeated hits must not resample climate");
        // These inputs deliberately have the same hash before mixing.
        helper.assertTrue(cache.getNoiseBiome(1, -31, 0) == desert, "Hash collisions must not reuse a different biome");
        helper.assertTrue(cache.getNoiseBiome(0, 0, 0) == plains, "Evicted samples must be recomputed");
        for (int y : new int[]{-4096, 0, 4096, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
            helper.assertTrue(cache.getNoiseBiome(-7500000, y, 7500000) == source.getNoiseBiome(-7500000, y, 7500000),
                    "Coordinates must not alias through packed position truncation");
        }
        for (int i = 0; i < 10000; i++) {
            int y = i % 257 - 128;
            helper.assertTrue(cache.getNoiseBiome(i - 5000, y, -i) == source.getNoiseBiome(i - 5000, y, -i),
                    "Eviction must preserve exact biome results");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sharedBiomeCachePreservesZoomAndReducesSampling(GameTestHelper helper) {
        var biome = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS);
        var desert = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.DESERT);
        BiomeManager.NoiseBiomeSource source = (x, y, z) -> ((x ^ y ^ z) & 1) == 0 ? biome : desert;
        int[] oldCalls = {0}, newCalls = {0};
        var cached = helper.getLevel().getBiomeManager().withDifferentSource(new CachedNoiseBiomeSource((x, y, z) -> {
            newCalls[0]++;
            return source.getNoiseBiome(x, y, z);
        }));
        for (int theme = 0; theme < 24; theme++) {
            var samples = new HashMap<BlockPos, Holder<Biome>>();
            var previous = helper.getLevel().getBiomeManager().withDifferentSource((x, y, z) ->
                    samples.computeIfAbsent(new BlockPos(x, y, z), pos -> {
                        oldCalls[0]++;
                        return source.getNoiseBiome(x, y, z);
                    }));
            for (int x = -16; x < 0; x++) for (int z = -16; z < 0; z++) {
                var pos = new BlockPos(x, 64 + Math.floorMod(x + z, 8), z);
                helper.assertTrue(cached.getBiome(pos) == previous.getBiome(pos), "Seeded biome zoom must remain unchanged");
            }
        }
        helper.assertTrue(newCalls[0] < oldCalls[0], "Sharing samples must reduce climate evaluation across features");
        MinecraftRedux.LOGGER.info("Biome cache comparison for 24 repeated 16x16 feature passes: {} -> {} climate samples",
                oldCalls[0], newCalls[0]);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void decorationCacheIsScopedAndRestoredAfterFailure(GameTestHelper helper) {
        var world = helper.getLevel();
        var generator = world.getChunkSource().getGenerator();
        var standalone = LandscapeBiomes.query(world, generator);
        try (var outer = LandscapeBiomes.begin(world, generator)) {
            var query = LandscapeBiomes.query(world, generator);
            helper.assertTrue(query == LandscapeBiomes.query(world, generator) && query != standalone,
                    "Features within a pass must share one lazy query");
            try {
                try (var inner = LandscapeBiomes.begin(world, generator)) {
                    helper.assertTrue(query != LandscapeBiomes.query(world, generator), "Nested passes need independent caches");
                    throw new IllegalStateException("test scope cleanup");
                }
            } catch (IllegalStateException expected) {
                helper.assertTrue("test scope cleanup".equals(expected.getMessage()), "Unexpected scope failure");
            }
            helper.assertTrue(query == LandscapeBiomes.query(world, generator), "Failure must restore the previous scope");
            var nether = world.getServer().getLevel(Level.NETHER);
            helper.assertTrue(query != LandscapeBiomes.query(nether, nether.getChunkSource().getGenerator()),
                    "Different dimensions must not share climate samples");
        }
        helper.assertTrue(LandscapeBiomes.query(world, generator) != LandscapeBiomes.query(world, generator),
                "Closing a pass must release its cache");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void keyframeSearchMatchesExistingTimingAtBoundaries(GameTestHelper helper) {
        for (int size : new int[]{1, 2, 7, 128}) {
            var frames = new Keyframe[size];
            for (int i = 0; i < size; i++) frames[i] = new Keyframe(i * 0.13F, new Vector3f(), AnimationChannel.Interpolations.LINEAR);
            for (float speed : new float[]{0.001F, 0.25F, 1, 2, 1000}) {
                for (int i = 0; i < size; i++) {
                    float time = frames[i].timestamp() * speed;
                    for (float elapsed : new float[]{-1, Math.nextDown(time), time, Math.nextUp(time), time + speed}) {
                        int expected = Math.max(0, Mth.binarySearch(0, size,
                                index -> elapsed <= frames[index].timestamp() * speed) - 1);
                        helper.assertTrue(Keyframe.previousIndex(frames, elapsed, speed) == expected,
                                "Optimized search must preserve exact keyframe boundaries and speed scaling");
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void animationInterpolationReusesStorageWithoutChangingMotion(GameTestHelper helper) {
        var initial = new Vector3f(1, 2, 3);
        var target = new Vector3f(9, -7, 15);
        var context = ModelPartAnimationContext.createWithProgress(0.125F, target, initial);
        var working = context.getCurrentVector();
        var expected = new Vector3f(initial);
        for (int i = 0; i < 1000; i++) {
            expected.set(Mth.lerp(0.125F, expected.x, target.x), Mth.lerp(0.125F, expected.y, target.y),
                    Mth.lerp(0.125F, expected.z, target.z));
            context.recalculateCurrentVector();
            helper.assertTrue(context.getCurrentVector() == working && working.equals(expected),
                    "Interpolation must preserve results while reusing its working vector");
        }
        helper.assertTrue(initial.equals(new Vector3f(1, 2, 3)), "Interpolation must not mutate the caller's starting vector");
        helper.succeed();
    }
}
