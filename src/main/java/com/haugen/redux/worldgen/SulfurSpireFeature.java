package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.stone.StoneContent;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

public final class SulfurSpireFeature extends Feature<SulfurSpireFeature.Config> {
    private static final net.minecraft.resources.ResourceLocation CRAGS = MinecraftRedux.id("sulfur_crags");

    public record Config(IntProvider height, int radius) implements FeatureConfiguration {
        static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                IntProvider.codec(2, 32).fieldOf("height").forGetter(Config::height),
                Codec.intRange(1, 4).fieldOf("radius").forGetter(Config::radius)
        ).apply(instance, Config::new));
    }

    public SulfurSpireFeature() { super(Config.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        var level = context.level();
        var base = context.origin();
        if (!level.isEmptyBlock(base) || !foundation(level.getBlockState(base.below()))) return false;

        var random = context.random();
        int height = context.config().height().sample(random);
        int radius = context.config().radius();
        if (base.getY() + height > level.getMaxBuildHeight()) return false;
        double angle = random.nextDouble() * Math.PI * 2;
        double dx = Math.cos(angle) * radius;
        double dz = Math.sin(angle) * radius;
        double shoulderHeight = height * (0.56 + random.nextDouble() * 0.24);
        double spurHeight = height * (0.32 + random.nextDouble() * 0.26);
        int bandPhase = random.nextInt(5);
        var noise = new LandscapeNoise(level.getSeed());
        boolean placed = false;
        int reach = radius * 2 + 2;
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) {
            int worldX = base.getX() + x, worldZ = base.getZ() + z;
            double warpedX = x + noise.field(worldX, worldZ, 11, 160) * 1.5;
            double warpedZ = z + noise.field(worldX, worldZ, 11, 161) * 1.5;
            double primary = summit(warpedX, warpedZ, radius, height);
            double shoulder = summit(warpedX - dx, warpedZ - dz, radius * 0.8, shoulderHeight);
            double spur = summit(warpedX + dz, warpedZ - dx, radius * 0.62, spurHeight);
            double peak = Math.max(primary, Math.max(shoulder, spur));
            int rise = (int) Math.round(Math.min(height, peak * (1 + noise.field(worldX, worldZ, 5, 162) * 0.18)));
            if (rise == 0) continue;
            var column = base.offset(x, 0, z);
            if (!level.ensureCanWrite(column)) continue;
            var floor = level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR_WG, column);
            if (Math.abs(floor.getY() - base.getY()) > 6 || !level.getBiome(floor).is(CRAGS)
                    || !foundation(level.getBlockState(floor.below()))) continue;
            int top = base.getY() + rise;
            int weathering = (int)Math.round(noise.field(worldX, worldZ, 10, 163) * 2);
            for (int y = floor.getY(); y < top; y++) {
                var pos = floor.atY(y);
                if (!level.isEmptyBlock(pos)) break;
                int band = Math.floorMod(y - base.getY() + bandPhase + weathering, 12);
                Block rock = switch (band) {
                    case 2, 3 -> Blocks.YELLOW_TERRACOTTA;
                    case 6, 7 -> Blocks.ORANGE_TERRACOTTA;
                    case 8 -> StoneContent.CINNABAR.base();
                    default -> StoneContent.SULFUR.base();
                };
                if (y == top - 1) rock = rise <= 3 && weathering < 0 ? Blocks.YELLOW_TERRACOTTA : StoneContent.SULFUR.base();
                if (!level.setBlock(pos, rock.defaultBlockState(), Block.UPDATE_CLIENTS)) break;
                placed = true;
            }
        }
        return placed;
    }

    private static double summit(double x, double z, double width, double height) {
        double distance = (Math.hypot(x, z) + 0.45 * Math.max(Math.abs(x), Math.abs(z))) / (1.45 * width);
        if (distance >= 1.25) return 0;
        // The outer apron tapers into the ground. The crown and inner sides stay steep.
        return height * (1 - 0.78 * Math.pow(Math.min(distance, 1), 0.72))
                * (1 - LandscapeNoise.smooth(0.83, 1.25, distance));
    }

    private static boolean foundation(BlockState ground) {
        return ground.is(BlockTags.TERRACOTTA) || ground.is(BlockTags.BASE_STONE_OVERWORLD)
                || ground.is(StoneContent.SULFUR.base()) || ground.is(StoneContent.CINNABAR.base());
    }
}
