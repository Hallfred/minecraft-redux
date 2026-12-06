package com.haugen.redux.worldgen.processor;

import com.haugen.redux.registry.ReduxStructureProcessorTypes;
import com.haugen.redux.worldgen.StructurePieceRoles;
import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** Short supports beneath existing building bases, outside the authored template blocks. */
public final class VillageFoundationProcessor extends StructureProcessor {
    public static final int DEPTH = 4;
    public static final int MANOR_DEPTH = 8;
    public static final VillageFoundationProcessor INSTANCE = new VillageFoundationProcessor(DEPTH);
    public static final VillageFoundationProcessor MANOR = new VillageFoundationProcessor(MANOR_DEPTH);
    public static final MapCodec<VillageFoundationProcessor> CODEC = MapCodec.unit(INSTANCE);
    private final int depthLimit;

    private VillageFoundationProcessor(int depthLimit) {
        this.depthLimit = depthLimit;
    }

    public static boolean appliesTo(ResourceLocation id) {
        return StructurePieceRoles.template(id) == StructurePieceRoles.Role.BUILDING;
    }

    public static boolean appliesToManor(ResourceLocation id) {
        return id.getNamespace().equals("minecraft") && id.getPath().startsWith("illager_mansion/manor_fixed/");
    }

    @Override
    public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos origin, BlockPos reference,
            List<StructureTemplate.StructureBlockInfo> originals, List<StructureTemplate.StructureBlockInfo> processed, StructurePlaceSettings settings) {
        var authored = new LongOpenHashSet();
        var bases = new Long2ObjectOpenHashMap<StructureTemplate.StructureBlockInfo>();
        for (var info : processed) {
            // Exported entrances use different heights. Anchor to the actual template base,
            // never to a doorway or a floor over an authored basement/stairwell void.
            if (info.pos().getY() > origin.getY()) continue;
            authored.add(info.pos().asLong());
            if (info.state().isAir() || info.state().is(Blocks.STRUCTURE_VOID)) continue;
            long column = BlockPos.asLong(info.pos().getX(), 0, info.pos().getZ());
            var previous = bases.get(column);
            if (previous == null || info.pos().getY() < previous.pos().getY()) bases.put(column, info);
        }

        var result = new ArrayList<>(processed);
        var bounds = settings.getBoundingBox();
        for (var base : bases.values()) {
            if (bounds != null && !bounds.isInside(base.pos())) continue;
            var material = material(base.state());
            if (material == null || base.nbt() != null) continue;
            for (int depth = 1; depth <= depthLimit; depth++) {
                var pos = base.pos().below(depth);
                if (pos.getY() >= origin.getY() || level.isOutsideBuildHeight(pos)
                        || bounds != null && !bounds.isInside(pos) || authored.contains(pos.asLong())) break;
                if (!replaceable(level.getBlockState(pos))) break;
                result.add(new StructureTemplate.StructureBlockInfo(pos, material, null));
            }
        }
        return result;
    }

    private static BlockState material(BlockState base) {
        if (base.is(BlockTags.DIRT) || base.is(Blocks.FARMLAND) || base.is(Blocks.WATER)) return Blocks.DIRT.defaultBlockState();
        if (base.is(Blocks.RED_SAND)) return Blocks.RED_SANDSTONE.defaultBlockState();
        if (base.is(BlockTags.SAND)) return Blocks.SANDSTONE.defaultBlockState();
        if (!base.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE,BlockPos.ZERO) || base.hasBlockEntity()) return null;
        if (base.is(BlockTags.PLANKS) || base.is(BlockTags.LOGS) || base.is(BlockTags.STONE_BRICKS)
                || base.is(BlockTags.TERRACOTTA) || base.is(BlockTags.BASE_STONE_OVERWORLD) || base.is(Blocks.COBBLESTONE)
                || base.is(Blocks.COBBLED_DEEPSLATE) || base.is(Blocks.BLACKSTONE)
                || base.is(Blocks.MOSSY_COBBLESTONE) || base.is(Blocks.BRICKS) || base.is(Blocks.MUD_BRICKS)
                || base.is(Blocks.SMOOTH_STONE) || base.is(Blocks.SANDSTONE) || base.is(Blocks.CUT_SANDSTONE)
                || base.is(Blocks.CHISELED_SANDSTONE) || base.is(Blocks.SMOOTH_SANDSTONE) || base.is(Blocks.RED_SANDSTONE)
                || base.is(Blocks.CUT_RED_SANDSTONE) || base.is(Blocks.CHISELED_RED_SANDSTONE) || base.is(Blocks.SMOOTH_RED_SANDSTONE)) return base;
        return null;
    }

    private static boolean replaceable(BlockState state) {
        if (state.hasBlockEntity() || state.getFluidState().is(FluidTags.LAVA)) return false;
        return state.isAir() || state.canBeReplaced() || state.is(Blocks.WATER)
                || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.CLAY) || state.is(Blocks.SNOW_BLOCK);
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return ReduxStructureProcessorTypes.VILLAGE_FOUNDATION_PROCESSOR.get();
    }
}
