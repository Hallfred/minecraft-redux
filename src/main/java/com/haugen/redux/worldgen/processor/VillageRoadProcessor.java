package com.haugen.redux.worldgen.processor;

import com.haugen.redux.registry.ReduxStructureProcessorTypes;
import com.haugen.redux.worldgen.StructureClearance;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.List;
import java.util.ArrayList;

/** Runs after gravity projection, protecting complete building plots including their air. */
public final class VillageRoadProcessor extends StructureProcessor {
    public static final VillageRoadProcessor INSTANCE = new VillageRoadProcessor();
    public static final MapCodec<VillageRoadProcessor> CODEC = MapCodec.unit(INSTANCE);

    private VillageRoadProcessor() {}

    public static boolean appliesTo(ResourceLocation id) {
        return (id.getNamespace().equals("minecraft") || id.getNamespace().equals("minecraft-redux"))
                && id.getPath().startsWith("village/") && id.getPath().contains("/streets/");
    }

    @Override
    public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level,BlockPos origin,BlockPos reference,
            List<StructureTemplate.StructureBlockInfo> originals,List<StructureTemplate.StructureBlockInfo> processed,StructurePlaceSettings settings) {
        if (!(level instanceof WorldGenLevel world)) return processed;
        var safe = new ArrayList<StructureTemplate.StructureBlockInfo>();
        for (var block : processed) if (!StructureClearance.blocksVillageRoad(world,block.pos())) safe.add(block);
        return safe;
    }

    @Override
    protected StructureProcessorType<?> getType() { return ReduxStructureProcessorTypes.VILLAGE_ROAD_PROCESSOR.get(); }
}
