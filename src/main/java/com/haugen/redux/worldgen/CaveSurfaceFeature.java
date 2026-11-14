package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** Chunk-local cave foundations: wall materials must exist before attached crystal/ice decorations can grow. */
public final class CaveSurfaceFeature extends Feature<CaveSurfaceFeature.Config> {
    public enum Material implements StringRepresentable {
        CRYSTAL, ICE, SANDSTONE;
        @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
        static final com.mojang.serialization.Codec<Material> CODEC = StringRepresentable.fromEnum(Material::values);
    }
    public record Config(Material material) implements FeatureConfiguration {
        public static final com.mojang.serialization.Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Material.CODEC.fieldOf("material").forGetter(Config::material)).apply(instance, Config::new));
    }
    public CaveSurfaceFeature() { super(Config.CODEC); }

    @Override public boolean place(FeaturePlaceContext<Config> context) {
        var world = context.level();
        var noise = new LandscapeNoise(world.getSeed());
        var geography = com.haugen.redux.worldgen.continent.ContinentalDensity.model(world.getLevel().getChunkSource().randomState());
        var query = LandscapeBiomes.query(world, context.chunkGenerator());
        var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,
                MinecraftRedux.id(switch (context.config().material()) {
                    case ICE -> "cave/ice_caves";
                    case CRYSTAL -> "cave/crystal_caves";
                    case SANDSTONE -> "cave/desert_caves";
                }));
        int x0 = context.origin().getX() & ~15, z0 = context.origin().getZ() & ~15;
        boolean changed = false;
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            int height = world.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
            boolean exposed = geography != null && height > world.getSeaLevel() + 4
                    && geography.sample(x, z).continentalness() > 0.05 && geography.exposedCaveStrength(x, z) > 0;
            int top = Math.min(world.getMaxBuildHeight() - 1, height - (exposed ? 0 : 12));
            for (int y = world.getMinBuildHeight() + 8; y < top; y++) {
                var pos = new BlockPos(x, y, z);
                var state = world.getBlockState(pos);
                boolean surfaceSoil = exposed && y >= height - 8 && (state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                        || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.SANDSTONE) || state.is(Blocks.CLAY)
                        || state.is(com.haugen.redux.content.biome.ThemedBlocks.PEAT_MUD)
                        || state.is(com.haugen.redux.content.biome.ThemedBlocks.SCREE));
                if (!state.is(BlockTags.BASE_STONE_OVERWORLD) && !surfaceSoil) continue;
                Direction face = null;
                for (var direction : Direction.values()) if (world.isEmptyBlock(pos.relative(direction))) { face = direction; break; }
                if (face == null || !query.apply(pos).is(key)) continue;
                double patch = noise.field(x + y * 0.35, z, 28, 101);
                if (context.config().material() == Material.ICE) {
                    world.setBlock(pos, (patch > 0.2 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState(), 2);
                } else if (context.config().material() == Material.SANDSTONE) {
                    // Existing floor patches replace sandstone; the foundation must precede them.
                    var material = face == Direction.UP && patch > 0.1 ? Blocks.SAND
                            : patch > 0.2 ? Blocks.SMOOTH_SANDSTONE : Blocks.SANDSTONE;
                    world.setBlock(pos, material.defaultBlockState(), 2);
                } else if (patch > -0.25) {
                    world.setBlock(pos, (noise.chance(x, z, 110 + y) < 0.06 ? Blocks.BUDDING_AMETHYST : Blocks.AMETHYST_BLOCK).defaultBlockState(), 2);
                    var at = pos.relative(face);
                    // Every write belongs to this chunk; neighboring generation order cannot overwrite its wall coating.
                    if ((at.getX() & ~15) == x0 && (at.getZ() & ~15) == z0 && noise.chance(x, z, 710 + y) < 0.18) {
                        var crystal = (noise.chance(x, z, 910 + y) < 0.3 ? Blocks.AMETHYST_CLUSTER : Blocks.LARGE_AMETHYST_BUD)
                                .defaultBlockState().setValue(AmethystClusterBlock.FACING, face);
                        if (crystal.canSurvive(world, at)) world.setBlock(at, crystal, 2);
                    }
                }
                changed = true;
            }
        }
        return changed;
    }
}
