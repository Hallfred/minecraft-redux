package com.haugen.redux;

import com.haugen.redux.worldgen.StructureClearance;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class VillageInteractionGameTests implements FabricGameTest {
    private static StructureClearance.Scope reserveVillage(WorldGenLevel level,List<BoundingBox> plots,List<BoundingBox> roads) {
        var all = new ArrayList<BoundingBox>();
        plots.forEach(box->all.add(box.inflatedBy(1)));
        roads.forEach(box->all.add(box.inflatedBy(1)));
        return StructureClearance.reserve(level,all,plots,roads);
    }

    private static void treeSite(GameTestHelper helper,BlockPos origin) {
        var level = helper.getLevel();
        for (int x=-4;x<=4;x++) for (int z=-4;z<=4;z++) for (int y=0;y<=12;y++) {
            level.setBlock(origin.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);
        }
        level.setBlock(origin.below(),Blocks.GRASS_BLOCK.defaultBlockState(),2);
    }

    private static ConfiguredFeature<?,?> oak(GameTestHelper helper) {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(ResourceLocation.withDefaultNamespace("oak"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void treesKeepAwayFromProjectedRoadsAndBuildingEdges(GameTestHelper helper) {
        var level = helper.getLevel();
        for (boolean road : new boolean[]{true,false}) {
            var root = new BlockPos(24000,110,24000+(road?0:32));
            treeSite(helper,root);
            var box = road ? BoundingBox.fromCorners(root.offset(-2,-12,-2),root.offset(2,-10,8))
                    : BoundingBox.fromCorners(root.offset(4,-2,-2),root.offset(12,10,8));
            try (var scope = reserveVillage(level,road?List.of():List.of(box),road?List.of(box):List.of())) {
                boolean placed = StructureClearance.biomeFeature(()->oak(helper).place(level,level.getChunkSource().getGenerator(),RandomSource.create(0),root));
                helper.assertTrue(!placed,"Trees must stay clear of village "+(road?"roads even when their projected heights differ":"buildings by more than the old two-block buffer"));
                var grass = new ConfiguredFeature<>(net.minecraft.world.level.levelgen.feature.Feature.SIMPLE_BLOCK,
                        new net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration(
                                net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.simple(Blocks.SHORT_GRASS)));
                helper.assertTrue(StructureClearance.biomeFeature(()->grass.place(level,level.getChunkSource().getGenerator(),RandomSource.create(0),root)),
                        "Ground cover must remain available inside the tree-only clearance buffer");
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void villageTreeDecorationsRespectRoadsAndLeaveDistantTreesAvailable(GameTestHelper helper) {
        var level = helper.getLevel();
        var root = new BlockPos(24128,110,24000);
        var far = root.offset(24,0,0);
        treeSite(helper,root);
        treeSite(helper,far);
        var road = BoundingBox.fromCorners(root.offset(-2,-8,-2),root.offset(2,-6,8));
        try (var scope = reserveVillage(level,List.of(),List.of(road))) {
            helper.assertTrue(!oak(helper).place(level,level.getChunkSource().getGenerator(),RandomSource.create(0),root),
                    "Structure-owned village trees must not grow in a road footprint");
            helper.assertTrue(oak(helper).place(level,level.getChunkSource().getGenerator(),RandomSource.create(0),far),
                    "Trees well outside the road must still generate");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void terrainFollowingRoadsCannotCarveUploadedFarms(GameTestHelper helper) {
        var level = helper.getLevel();
        var templates = level.getStructureManager();
        var pool = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL).get(ResourceLocation.withDefaultNamespace("village/plains/houses"));
        var farm = pool.getShuffledTemplates(RandomSource.create(1)).stream().filter(piece->piece.toString().contains("large_farm_2")).findFirst().orElseThrow();
        var road = StructurePoolElement.single("minecraft:village/plains/streets/straight_01").apply(StructureTemplatePool.Projection.TERRAIN_MATCHING);
        for (var rotation : Rotation.values()) {
            var origin = new BlockPos(25000+rotation.ordinal()*64,110,25000);
            var plot = farm.getBoundingBox(templates,origin,rotation);
            var roadOrigin = new BlockPos(plot.getCenter().getX(),110,plot.getCenter().getZ());
            var street = road.getBoundingBox(templates,roadOrigin,rotation);
            var before = new HashMap<BlockPos,BlockState>();
            try (var scope = reserveVillage(level,List.of(plot),List.of(street))) {
                helper.assertTrue(farm.place(templates,level,level.structureManager(),level.getChunkSource().getGenerator(),origin,origin,rotation,
                        BoundingBox.infinite(),RandomSource.create(0),LiquidSettings.IGNORE_WATERLOGGING,false),"Uploaded farm must place");
                for (var pos : BlockPos.betweenClosed(plot.minX(),plot.minY(),plot.minZ(),plot.maxX(),plot.maxY(),plot.maxZ())) {
                    before.put(pos.immutable(),level.getBlockState(pos));
                }
                road.place(templates,level,level.structureManager(),level.getChunkSource().getGenerator(),roadOrigin,roadOrigin,rotation,
                        BoundingBox.infinite(),RandomSource.create(0),LiquidSettings.IGNORE_WATERLOGGING,false);
            }
            long damaged = before.entrySet().stream().filter(entry->level.getBlockState(entry.getKey()).getBlock()!=entry.getValue().getBlock()).count();
            helper.assertTrue(damaged==0,"Terrain-following road changed "+damaged+" farm blocks for "+rotation);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void roadsRespectFuturePlotsButStillPlaceOutsideThem(GameTestHelper helper) {
        var level = helper.getLevel();
        var templates = level.getStructureManager();
        var road = StructurePoolElement.single("minecraft:village/plains/streets/straight_01").apply(StructureTemplatePool.Projection.TERRAIN_MATCHING);
        for (var rotation : Rotation.values()) {
            var root = new BlockPos(26000+rotation.ordinal()*64,110,26000);
            var street = road.getBoundingBox(templates,root,rotation);
            var futurePlot = new BoundingBox(street.minX(),110,street.minZ(),street.maxX(),118,street.maxZ());
            var outside = root.offset(32,0,0);
            var freeStreet = road.getBoundingBox(templates,outside,rotation);
            for (var box : List.of(street,freeStreet)) for (int x=box.minX();x<=box.maxX();x++) for (int z=box.minZ();z<=box.maxZ();z++) {
                level.setBlock(new BlockPos(x,109,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);
                for (int y=110;y<=125;y++) level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);
            }
            try (var scope = reserveVillage(level,List.of(futurePlot),List.of(street,freeStreet))) {
                road.place(templates,level,level.structureManager(),level.getChunkSource().getGenerator(),root,root,rotation,
                        BoundingBox.infinite(),RandomSource.create(0),LiquidSettings.IGNORE_WATERLOGGING,false);
                for (int x=street.minX();x<=street.maxX();x++) for (int z=street.minZ();z<=street.maxZ();z++) {
                    helper.assertTrue(level.getBlockState(new BlockPos(x,109,z)).is(Blocks.GRASS_BLOCK),
                            "Roads must respect future building plots even before the building has placed");
                }
                road.place(templates,level,level.structureManager(),level.getChunkSource().getGenerator(),outside,outside,rotation,
                        BoundingBox.infinite(),RandomSource.create(0),LiquidSettings.IGNORE_WATERLOGGING,false);
                int paths = 0;
                for (int x=freeStreet.minX();x<=freeStreet.maxX();x++) for (int z=freeStreet.minZ();z<=freeStreet.maxZ();z++) {
                    if (level.getBlockState(new BlockPos(x,109,z)).is(Blocks.DIRT_PATH)) paths++;
                }
                helper.assertTrue(paths>0,"Roads outside protected plots must still generate normally");
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void reservationsAreReleasedBeforeLaterTicks(GameTestHelper helper) {
        var level = helper.getLevel();
        var root = new BlockPos(24400,110,24000);
        try (var scope = reserveVillage(level,List.of(BoundingBox.fromCorners(root,root.offset(8,8,8))),List.of())) {
            StructureClearance.biomeFeature(()->true);
        }
        helper.runAfterDelay(40,()-> {
            helper.assertTrue(!StructureClearance.biomeFeature(()->StructureClearance.protects(level,root)),"Village reservation scopes must not leak across ticks");
            helper.succeed();
        });
    }
}
