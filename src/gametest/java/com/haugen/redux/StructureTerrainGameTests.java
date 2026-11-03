package com.haugen.redux;

import com.haugen.redux.worldgen.StructureClearance;
import com.haugen.redux.worldgen.StructureTerrain;
import com.mojang.serialization.JsonOps;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.EmptyPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntBinaryOperator;

public class StructureTerrainGameTests implements FabricGameTest {
    @FunctionalInterface private interface Ground { BlockState at(int x, int y, int z); }

    private static final class TerrainGenerator extends FlatLevelSource {
        private final Ground ground;
        final AtomicInteger columns = new AtomicInteger();
        TerrainGenerator(GameTestHelper helper, Ground ground) {
            super(FlatLevelGeneratorSettings.getDefault(helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME),
                    helper.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE_SET), helper.getLevel().registryAccess().lookupOrThrow(Registries.PLACED_FEATURE)));
            this.ground = ground;
        }
        @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor height, RandomState random) {
            columns.incrementAndGet();
            var states = new BlockState[height.getHeight()];
            for (int i = 0; i < states.length; i++) states[i] = ground.at(x, height.getMinBuildHeight() + i, z);
            return new NoiseColumn(height.getMinBuildHeight(), states);
        }
        @Override public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor height, RandomState random) {
            for (int y = height.getMaxBuildHeight() - 1; y >= height.getMinBuildHeight(); y--)
                if (type.isOpaque().test(ground.at(x, y, z))) return y + 1;
            return height.getMinBuildHeight();
        }
    }

    private static Ground land(IntBinaryOperator height) {
        return (x, y, z) -> (y < height.applyAsInt(x, z) ? Blocks.STONE : Blocks.AIR).defaultBlockState();
    }

    private static Structure.GenerationContext context(GameTestHelper helper, net.minecraft.world.level.chunk.ChunkGenerator generator) {
        return new Structure.GenerationContext(helper.getLevel().registryAccess(), generator, generator.getBiomeSource(),
                helper.getLevel().getChunkSource().randomState(), helper.getLevel().getStructureManager(), 1,
                new ChunkPos(0, 0), helper.getLevel(), holder -> true);
    }

    private static Structure structure(GameTestHelper helper, String id) {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE).get(ResourceLocation.parse(id));
    }

    private static Structure.GenerationStub layout(GameTestHelper helper, int entrance, AtomicInteger builds, BoundingBox... boxes) {
        return new Structure.GenerationStub(new BlockPos(8, entrance, 8), builder -> {
            builds.incrementAndGet();
            var element = net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement
                    .single("minecraft-redux:village/plains/town_centers/well").apply(StructureTemplatePool.Projection.RIGID);
            for (var box : boxes) builder.addPiece(new PoolElementStructurePiece(helper.getLevel().getStructureManager(),
                    element, new BlockPos(box.minX(), box.minY(), box.minZ()), 0, Rotation.NONE, box, LiquidSettings.APPLY_WATERLOGGING));
        });
    }

    private static Optional<Structure.GenerationStub> check(GameTestHelper helper, String id, Ground ground, int entrance, BoundingBox... boxes) {
        return StructureTerrain.validate(structure(helper, id), context(helper, new TerrainGenerator(helper, ground)),
                Optional.of(layout(helper, entrance, new AtomicInteger(), boxes)));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void completedFootprintsRejectCliffsWaterAndRemoteObstructions(GameTestHelper helper) {
        var root = new BoundingBox(0, 69, 0, 16, 84, 16);
        var annex = new BoundingBox(48, 69, 0, 64, 84, 16);
        var name = "minecraft-redux:illager_camp";
        helper.assertTrue(check(helper, name, land((x,z) -> 70), 70, root, annex).isPresent(), "A flat clear site must remain eligible");
        helper.assertTrue(check(helper, name, land((x,z) -> 70 + Math.floorDiv(x, 24)), 70, root, annex).isPresent(), "Gentle terrain within the foundation allowance must survive");
        helper.assertTrue(check(helper, name, land((x,z) -> x >= 40 ? 85 : 70), 70, root, annex).isEmpty(), "A cliff under an annex must reject the whole structure despite a flat center");
        helper.assertTrue(check(helper, name, (x,y,z) -> x >= 40 && y >= 68 && y < 73 ? Blocks.WATER.defaultBlockState() : land((dx,dz)->68).at(x,y,z),
                70, root, annex).isEmpty(), "Water under a distant building must reject a dry surface structure");
        helper.assertTrue(check(helper, name, (x,y,z) -> x >= 48 && y >= 78 && y <= 85 ? Blocks.STONE.defaultBlockState() : land((dx,dz)->70).at(x,y,z),
                70, root, annex).isEmpty(), "Overhanging terrain must not occupy the roof or interior clearance");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void eachSurfaceStructureUsesTheCommonGenerationGate(GameTestHelper helper) {
        for (var name : List.of("minecraft-redux:desert_outpost", "minecraft-redux:mage_tower", "minecraft-redux:iceologer_cabin",
                "minecraft-redux:illusioner_shack", "minecraft-redux:remnant_taiga_castle", "minecraft:jungle_pyramid")) {
            var structure = structure(helper, name);
            helper.assertTrue(structure.findValidGenerationPoint(context(helper, new TerrainGenerator(helper, land((x,z)->70)))).isPresent(),
                    "Clear flat terrain must permit " + name);
            helper.assertTrue(structure.findValidGenerationPoint(context(helper, new TerrainGenerator(helper, land((x,z)->70 + x / 2)))).isEmpty(),
                    "The production generation entry point must reject steep terrain for " + name);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void villagesAllowGentleSettlementSlopesButRejectCliffsAndFlooding(GameTestHelper helper) {
        var center = new BoundingBox(0,69,0,16,84,16);
        var upperHouse = new BoundingBox(48,75,0,64,91,16);
        Ground gentle = land((x,z)->70+Math.floorDiv(x,10));
        for (String variant : List.of("plains","desert","savanna","snowy","taiga")) {
            var id = "minecraft:village_"+variant;
            helper.assertTrue(check(helper,id,gentle,70,center,upperHouse).isPresent(),
                    "Village pieces on a gentle slope must remain eligible: "+id);
            helper.assertTrue(check(helper,id,land((x,z)->x>=40?100:70),70,center,upperHouse).isEmpty(),
                    "The eased village allowance must still reject cliffs beneath distant houses");
            helper.assertTrue(check(helper,id,(x,y,z)->x>=40 && y>=70 && y<80 ? Blocks.WATER.defaultBlockState()
                    : land((dx,dz)->70).at(x,y,z),70,center,upperHouse).isEmpty(),
                    "The eased village allowance must still reject flooded building sites");
        }
        helper.assertTrue(check(helper,"minecraft-redux:illager_camp",gentle,70,center,upperHouse).isEmpty(),
                "The additional slope allowance must apply only to villages");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void villageRoadProjectionDoesNotOverrideBuildingClearance(GameTestHelper helper) {
        var templates = helper.getLevel().getStructureManager();
        var roadElement = net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement
                .single("minecraft:village/plains/streets/straight_01").apply(StructureTemplatePool.Projection.TERRAIN_MATCHING);
        var road = new PoolElementStructurePiece(templates,roadElement,new BlockPos(32,62,0),0,Rotation.NONE,
                new BoundingBox(32,62,0,48,85,16),LiquidSettings.APPLY_WATERLOGGING);
        var village = structure(helper,"minecraft:village_plains");
        var gentle = context(helper,new TerrainGenerator(helper,land((x,z)->70+Math.floorDiv(x,10))));
        helper.assertTrue(StructureTerrain.validate(village,gentle,Optional.of(new Structure.GenerationStub(new BlockPos(8,70,8),
                builder->builder.addPiece(road)))).isPresent(),"Projected streets must follow gentle terrain rather than reserve a rigid interior");
        Ground ledge = (x,y,z)->x>=32 && y>=73 && y<=74 ? Blocks.STONE.defaultBlockState() : land((dx,dz)->70).at(x,y,z);
        for (boolean roadFirst : new boolean[]{true,false}) {
            var house = layout(helper,70,new AtomicInteger(),new BoundingBox(32,69,0,48,84,16)).getPiecesBuilder().build().pieces().getFirst();
            var stub = new Structure.GenerationStub(new BlockPos(8,70,8),builder->{
                if (roadFirst) builder.addPiece(road);
                builder.addPiece(house);
                if (!roadFirst) builder.addPiece(road);
            });
            helper.assertTrue(StructureTerrain.validate(village,context(helper,new TerrainGenerator(helper,ledge)),Optional.of(stub)).isEmpty(),
                    "A terrain-matching street must not hide a rigid house obstruction, regardless of piece order");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void netherAndCaveSettlementsSeekDryFloorsWithHeadroom(GameTestHelper helper) {
        var box = new BoundingBox(0, 59, 0, 20, 78, 20);
        Ground cavern = (x,y,z) -> (y < 50 || y >= 105 ? Blocks.NETHERRACK : Blocks.AIR).defaultBlockState();
        var found = check(helper, "minecraft-redux:hamlet", cavern, 60, box).orElseThrow();
        helper.assertTrue(found.position().getY() == 50 && found.getPiecesBuilder().getBoundingBox().minY() == 49,
                "A Nether settlement must move to an actual cave floor instead of floating at a sampled Y");
        helper.assertTrue(check(helper, "minecraft-redux:hamlet", (x,y,z)->(y < 50 || y >= 58 ? Blocks.NETHERRACK : Blocks.AIR).defaultBlockState(),
                60, new BoundingBox(0,59,0,20,78,20)).isEmpty(), "A low ceiling must reject the settlement");
        helper.assertTrue(check(helper, "minecraft-redux:piglin_camp", (x,y,z)-> y < 40 ? Blocks.NETHERRACK.defaultBlockState()
                : y < 64 ? Blocks.LAVA.defaultBlockState() : Blocks.AIR.defaultBlockState(), 60,
                new BoundingBox(0,59,0,20,78,20)).isEmpty(), "Piglin settlements must not sit on lava");
        helper.assertTrue(check(helper, "minecraft-redux:underground/oak_cabin", (x,y,z)->(y < -20 || y >= 8 ? Blocks.STONE : Blocks.AIR).defaultBlockState(),
                -10, new BoundingBox(0,-11,0,12,1,12)).isPresent(), "Cave cabins must find a floor in an open cavern");
        helper.assertTrue(check(helper, "minecraft:fortress", cavern, 60, new BoundingBox(0,59,0,40,90,40)).isPresent(),
                "Fortress bridges must be able to span a clear cavern above its floor");
        helper.assertTrue(check(helper, "minecraft:fortress", (x,y,z)->(y<50||y>=70?Blocks.NETHERRACK:Blocks.AIR).defaultBlockState(),
                60,new BoundingBox(0,59,0,40,90,40)).isEmpty(), "Fortress rooms must not be forced into a low cavern roof");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void oceanFloatingAndBuriedStructuresKeepTheirIntendedSettings(GameTestHelper helper) {
        Ground ocean = (x,y,z)-> y < 35 ? Blocks.STONE.defaultBlockState() : y < 63 ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        helper.assertTrue(check(helper, "minecraft:ocean_ruin_cold", ocean, 34, new BoundingBox(0,90,0,12,98,12)).isPresent(), "Ocean ruins must accept a level seabed and water above it");
        helper.assertTrue(check(helper, "minecraft:ocean_ruin_cold", land((x,z)->70), 70, new BoundingBox(0,90,0,12,98,12)).isEmpty(), "Ocean ruins must reject dry terrain");
        var wreck = check(helper,"minecraft:shipwreck",ocean,35,new BoundingBox(0,90,0,24,104,10)).orElseThrow();
        helper.assertTrue(wreck.getPiecesBuilder().getBoundingBox().minY()==35 && wreck.position().getY()==35,
                "Deferred ocean templates must be checked and reserved at the seabed height, without moving the entrance twice");
        var beached = check(helper,"minecraft:shipwreck_beached",land((x,z)->70),70,new BoundingBox(0,90,0,24,104,10)).orElseThrow();
        helper.assertTrue(beached.getPiecesBuilder().getBoundingBox().minY()<70 && beached.position().getY()==70,
                "Beach wrecks must remain available on flat dry shores with their intended half-buried hulls");
        helper.assertTrue(check(helper, "minecraft-redux:end_castle", land((x,z)->64), 100, new BoundingBox(0,80,0,24,145,24)).isPresent(), "A floating castle must not need ground beneath it");
        helper.assertTrue(check(helper, "minecraft-redux:end_castle", land((x,z)->110), 100, new BoundingBox(0,80,0,24,145,24)).isEmpty(), "Floating castles must not intersect an End island");
        helper.assertTrue(check(helper, "minecraft:stronghold", land((x,z)->100), -30, new BoundingBox(0,-40,0,24,-20,24)).isPresent(), "Strongholds must still carve rooms into underground rock");
        helper.assertTrue(check(helper, "minecraft:stronghold", land((x,z)->100), -60, new BoundingBox(0,-64,0,24,-20,24)).isEmpty(), "Structures must not intersect the bottom build boundary");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void validationMaterializesOnceAndMovesJunctionsWithRooms(GameTestHelper helper) {
        var builds = new AtomicInteger();
        var result = StructureTerrain.validate(structure(helper,"minecraft-redux:illager_camp"), context(helper,new TerrainGenerator(helper,land((x,z)->70))),
                Optional.of(layout(helper,70,builds,new BoundingBox(0,69,0,24,85,24)))).orElseThrow();
        result.getPiecesBuilder(); result.getPiecesBuilder();
        helper.assertTrue(builds.get() == 1, "Lazy layouts must not be rerolled by validation or later placement");
        var piece = new PoolElementStructurePiece(helper.getLevel().getStructureManager(), EmptyPoolElement.INSTANCE, new BlockPos(0,59,0),
                0, Rotation.NONE, new BoundingBox(0,59,0,20,75,20), LiquidSettings.APPLY_WATERLOGGING);
        piece.addJunction(new net.minecraft.world.level.levelgen.structure.pools.JigsawJunction(0,60,0,3,StructureTemplatePool.Projection.RIGID));
        var stub = new Structure.GenerationStub(new BlockPos(8,60,8), builder->builder.addPiece(piece));
        var moved = StructureTerrain.validate(structure(helper,"minecraft-redux:hamlet"), context(helper,new TerrainGenerator(helper,
                (x,y,z)->(y<50||y>=100?Blocks.NETHERRACK:Blocks.AIR).defaultBlockState())), Optional.of(stub)).orElseThrow();
        helper.assertTrue(moved.position().getY() == 50 && piece.getPosition().getY() == 49 && piece.getJunctions().getFirst().getSourceGroundY() == 50,
                "Room coordinates and terrain-blending junctions must move together");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2400)
    public void villageTownCentersRemainAvailableAboveBedrock(GameTestHelper helper) {
        var terrain = new TerrainGenerator(helper,land((x,z)->70));
        var village = structure(helper,"minecraft:village_plains");
        var centers = new java.util.HashSet<String>();
        for (int seed = 0; seed < 64; seed++) {
            var context = new Structure.GenerationContext(helper.getLevel().registryAccess(),terrain,terrain.getBiomeSource(),
                    helper.getLevel().getChunkSource().randomState(),helper.getLevel().getStructureManager(),seed,new ChunkPos(0,0),helper.getLevel(),holder->true);
            var stub = village.findValidGenerationPoint(context);
            if (stub.isEmpty()) continue;
            var root = (PoolElementStructurePiece)stub.get().getPiecesBuilder().build().pieces().getFirst();
            var json = net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement.CODEC
                    .encodeStart(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE),root.getElement()).getOrThrow().getAsJsonObject();
            centers.add(json.get("location").getAsString().replace("/zombie/","/"));
        }
        helper.assertTrue(centers.contains("minecraft-redux:village/plains/town_centers/well") && centers.size()>=3,
                "Safe natural-height terrain must retain town centers, including the deep village well: "+centers);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void decorationReservationsDoNotBlockStructureFeaturesAndAlwaysClear(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(1,3,1));
        var tree = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(ResourceLocation.withDefaultNamespace("oak"));
        try (var scope = StructureClearance.reserve(level,List.of(BoundingBox.fromCorners(origin.offset(-2,-2,-2),origin.offset(2,8,2))))) {
            helper.assertTrue(!StructureClearance.protects(level,origin), "Normal structure and player writes must not be blocked");
            helper.assertTrue(!StructureClearance.biomeFeature(()->tree.place(level,level.getChunkSource().getGenerator(),RandomSource.create(0),origin)),
                    "Biome trees must not start inside a structure reservation");
            level.setBlock(origin.below(),Blocks.GRASS_BLOCK.defaultBlockState(),3);
            var grass = new net.minecraft.world.level.levelgen.feature.ConfiguredFeature<>(net.minecraft.world.level.levelgen.feature.Feature.SIMPLE_BLOCK,
                    new net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration(
                            net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.simple(Blocks.SHORT_GRASS)));
            helper.assertTrue(StructureClearance.biomeFeature(()->grass.place(level,level.getChunkSource().getGenerator(),RandomSource.create(0),origin)),
                    "Ground-cover features must still reach their placements inside a reservation");
            level.setBlock(origin,Blocks.AIR.defaultBlockState(),3);
            level.setBlock(origin.below(),Blocks.END_STONE.defaultBlockState(),3);
            var chorus = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).get(MinecraftRedux.id("structure/chorus_plant"));
            helper.assertTrue(chorus.place(level,level.getChunkSource().getGenerator(),RandomSource.create(0),origin), "Structure-owned features must still place");
            try { StructureClearance.biomeFeature(()->{ throw new IllegalStateException("fixture"); }); } catch (IllegalStateException expected) { }
            helper.assertTrue(!StructureClearance.protects(level,origin), "An exception must not leave biome-feature mode enabled");
        }
        helper.assertTrue(!StructureClearance.biomeFeature(()->StructureClearance.protects(level,origin)), "The generation thread must release its reservation");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2400)
    public void villagesRemainAvailableAtDefaultWorldCandidates(GameTestHelper helper) {
        var level = helper.getLevel();
        var access = level.registryAccess();
        var generator = (net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator)access.registryOrThrow(Registries.WORLD_PRESET)
                .getHolderOrThrow(net.minecraft.world.level.levelgen.presets.WorldPresets.NORMAL).value().createWorldDimensions().overworld();
        var settings = generator.generatorSettings().value();
        var placement = (net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement)access.registryOrThrow(Registries.STRUCTURE_SET)
                .getHolderOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructureSets.VILLAGES).value().placement();
        int totalAccepted = 0;
        for (long seed : new long[]{1,8675309}) {
            var random = RandomState.create(settings,access.lookupOrThrow(Registries.NOISE),seed);
            int eligible = 0, coreSites = 0, validRoots = 0, accepted = 0;
            for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
                var pos = placement.getPotentialStructureChunk(seed,x*placement.spacing(),z*placement.spacing());
                int px = pos.getMinBlockX()+8, pz = pos.getMinBlockZ()+8;
                int y = generator.getBaseHeight(px,pz,Heightmap.Types.WORLD_SURFACE_WG,level,random);
                var biome = generator.getBiomeSource().getNoiseBiome(px>>2,y>>2,pz>>2,random.sampler());
                for (String variant : List.of("plains","desert","savanna","snowy","taiga")) {
                    var village = structure(helper,"minecraft:village_"+variant);
                    if (!village.biomes().contains(biome)) continue;
                    eligible++;
                    var context = new Structure.GenerationContext(access,generator,generator.getBiomeSource(),random,level.getStructureManager(),
                            seed,pos,level,village.biomes()::contains);
                    if (com.haugen.redux.worldgen.VillagePlacement.hasFlatTerrain(context)) coreSites++;
                    var previewContext = new Structure.GenerationContext(access,generator,generator.getBiomeSource(),random,level.getStructureManager(),
                            seed,pos,level,village.biomes()::contains);
                    var preview = ((net.minecraft.world.level.levelgen.structure.structures.JigsawStructure)village).findGenerationPoint(previewContext);
                    if (preview.isPresent()) {
                        var root = preview.get().position();
                        if (village.biomes().contains(generator.getBiomeSource().getNoiseBiome(root.getX()>>2,root.getY()>>2,root.getZ()>>2,random.sampler()))) validRoots++;
                    }
                    var start = village.findValidGenerationPoint(context);
                    if (start.isPresent()) {
                        accepted++;
                        var repeatContext = new Structure.GenerationContext(access,generator,generator.getBiomeSource(),random,level.getStructureManager(),
                                seed,pos,level,village.biomes()::contains);
                        var repeat = village.findValidGenerationPoint(repeatContext).orElseThrow();
                        var bounds = start.get().getPiecesBuilder().build().pieces().stream().map(piece->piece.getBoundingBox().toString()).toList();
                        var repeatedBounds = repeat.getPiecesBuilder().build().pieces().stream().map(piece->piece.getBoundingBox().toString()).toList();
                        helper.assertTrue(start.get().position().equals(repeat.position()) && bounds.equals(repeatedBounds),
                                "Village retries must produce deterministic layouts for generation and locate");
                    }
                }
            }
            MinecraftRedux.LOGGER.info("Default-world village candidates seed={}: {} biome-eligible, {} coarse sites, {} valid roots, {} accepted",seed,eligible,coreSites,validRoots,accepted);
            helper.assertTrue(eligible>0 && coreSites>0,"The sample must exercise eligible inland village candidates");
            helper.assertTrue(accepted>0,"Default worlds must retain actual village starts for seed "+seed);
            totalAccepted += accepted;
        }
        helper.assertTrue(totalAccepted>0,"Default worlds must retain actual village starts across the sampled seeds");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2400)
    public void realLandscapeSamplingRetainsSuitableSites(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var settings = access.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(net.minecraft.world.level.levelgen.NoiseGeneratorSettings.OVERWORLD);
        var biome = access.registryOrThrow(Registries.BIOME).getHolderOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS);
        var generator = new net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator(new net.minecraft.world.level.biome.FixedBiomeSource(biome),settings);
        var random = RandomState.create(settings.value(),access.lookupOrThrow(Registries.NOISE),8675309);
        var structure = structure(helper,"minecraft-redux:remnant_bee_keeper");
        int accepted = 0, rejected = 0;
        for (int x = -8192; x <= 8192; x += 2048) for (int z = -8192; z <= 8192; z += 2048) {
            var context = new Structure.GenerationContext(access,generator,generator.getBiomeSource(),random,helper.getLevel().getStructureManager(),
                    8675309,new ChunkPos(x>>4,z>>4),helper.getLevel(),holder->true);
            if (structure.findValidGenerationPoint(context).isPresent()) accepted++; else rejected++;
        }
        helper.assertTrue(accepted>0 && rejected>0,"The terrain policy must retain real clear sites and reject unsuitable ones: "+accepted+"/"+rejected);
        MinecraftRedux.LOGGER.info("Structure site sampling on real terrain: {} accepted, {} rejected",accepted,rejected);
        var netherSettings = access.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(net.minecraft.world.level.levelgen.NoiseGeneratorSettings.NETHER);
        var netherBiome = access.registryOrThrow(Registries.BIOME).getHolderOrThrow(net.minecraft.world.level.biome.Biomes.NETHER_WASTES);
        var nether = new net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator(new net.minecraft.world.level.biome.FixedBiomeSource(netherBiome),netherSettings);
        var netherRandom = RandomState.create(netherSettings.value(),access.lookupOrThrow(Registries.NOISE),8675309);
        var camp = structure(helper,"minecraft-redux:piglin_camp");
        int camps = 0;
        for (int x = -6144; x <= 6144; x += 2048) for (int z = -6144; z <= 6144; z += 2048) {
            var context = new Structure.GenerationContext(access,nether,nether.getBiomeSource(),netherRandom,helper.getLevel().getStructureManager(),
                    8675309,new ChunkPos(x>>4,z>>4),LevelHeightAccessor.create(0,256),holder->true);
            if (camp.findValidGenerationPoint(context).isPresent()) camps++;
        }
        helper.assertTrue(camps>0 && camps<49,"Nether camps must retain real dry sites without accepting every cavern: "+camps);
        MinecraftRedux.LOGGER.info("Nether camp sites on real terrain: {} accepted of 49",camps);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2400)
    public void locatePredictionUsesTheSameTerrainRulesAsGeneration(GameTestHelper helper) {
        var level = helper.getLevel();
        var access = level.registryAccess();
        var settings = access.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(net.minecraft.world.level.levelgen.NoiseGeneratorSettings.OVERWORLD);
        var plains = access.registryOrThrow(Registries.BIOME).getHolderOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS);
        var generator = new net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator(new net.minecraft.world.level.biome.FixedBiomeSource(plains),settings);
        var random = RandomState.create(settings.value(),access.lookupOrThrow(Registries.NOISE),8675309);
        var structure = structure(helper,"minecraft-redux:illager_camp");
        var check = new net.minecraft.world.level.levelgen.structure.StructureCheck(
                (pos,visitor)->java.util.concurrent.CompletableFuture.completedFuture(null),access,level.getStructureManager(),level.dimension(),
                generator,random,level,generator.getBiomeSource(),8675309,level.getServer().getFixerUpper());
        var placement = new net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement(32,8,
                net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType.LINEAR,1);
        for (var pos : List.of(new ChunkPos(0,0),new ChunkPos(128,128),new ChunkPos(-256,128),new ChunkPos(256,-128))) {
            var expected = structure.findValidGenerationPoint(new Structure.GenerationContext(access,generator,generator.getBiomeSource(),random,
                    level.getStructureManager(),8675309,pos,level,structure.biomes()::contains)).isPresent();
            var actual = check.checkStart(pos,structure,placement,false);
            helper.assertTrue((actual==net.minecraft.world.level.levelgen.structure.StructureCheckResult.CHUNK_LOAD_NEEDED)==expected,
                    "Locate predictions must use the same terrain rules as generation at "+pos);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "structure_feature_clearance", timeoutTicks = 2400)
    public void realDecorationCannotWriteAcrossAReservedStructureBoundary(GameTestHelper helper) throws Exception {
        var server = helper.getLevel().getServer();
        var access = server.registryAccess();
        var featureJson = """
                        {"feature":{"type":"minecraft:block_column","config":{
                          "direction":"east","prioritize_tip":false,"allowed_placement":{"type":"minecraft:all_of","predicates":[]},
                          "layers":[{"height":32,"provider":{"type":"minecraft:simple_state_provider","state":{"Name":"minecraft:obsidian"}}}]}},
                         "placement":[{"type":"minecraft:height_range","height":{"type":"minecraft:uniform",
                           "min_inclusive":{"absolute":70},"max_inclusive":{"absolute":70}}}]}
                        """;
        var feature = net.minecraft.world.level.levelgen.placement.PlacedFeature.DIRECT_CODEC.parse(access.createSerializationContext(JsonOps.INSTANCE),
                JsonParser.parseString(featureJson)).getOrThrow();
        var grass = net.minecraft.world.level.levelgen.placement.PlacedFeature.DIRECT_CODEC.parse(access.createSerializationContext(JsonOps.INSTANCE),
                JsonParser.parseString(featureJson.replace("minecraft:obsidian","minecraft:short_grass").replace("\"absolute\":70","\"absolute\":72"))).getOrThrow();
        var oak = access.registryOrThrow(Registries.CONFIGURED_FEATURE).getHolderOrThrow(net.minecraft.resources.ResourceKey.create(
                Registries.CONFIGURED_FEATURE,ResourceLocation.withDefaultNamespace("oak")));
        var roadTree = new net.minecraft.world.level.levelgen.placement.PlacedFeature(oak,List.of(
                net.minecraft.world.level.levelgen.placement.HeightRangePlacement.uniform(
                        net.minecraft.world.level.levelgen.VerticalAnchor.absolute(74),net.minecraft.world.level.levelgen.VerticalAnchor.absolute(74))));
        var biome = access.registryOrThrow(Registries.BIOME).getHolderOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS);
        var settings = new FlatLevelGeneratorSettings(Optional.of(net.minecraft.core.HolderSet.direct()),biome,List.of(Holder.direct(feature),Holder.direct(grass),Holder.direct(roadTree)));
        settings.getLayersInfo().add(new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(1,Blocks.BEDROCK));
        settings.updateLayers();
        settings.setAddLakes(); // An isolated real decoration pass with just the crossing feature.
        var generator = new FlatLevelSource(settings);
        var storageField = java.util.Arrays.stream(net.minecraft.server.MinecraftServer.class.getDeclaredFields())
                .filter(field->field.getType()==net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess.class).findFirst().orElseThrow();
        storageField.setAccessible(true);
        var storage = (net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess)storageField.get(server);
        var stem = new net.minecraft.world.level.dimension.LevelStem(helper.getLevel().dimensionTypeRegistration(),generator);
        var dimension = net.minecraft.resources.ResourceKey.create(Registries.DIMENSION,MinecraftRedux.id("clearance_regression_"+java.util.UUID.randomUUID()));
        var progress = new net.minecraft.server.level.progress.ChunkProgressListener() {
            public void updateSpawnPos(ChunkPos pos) {} public void onStatusChange(ChunkPos pos,net.minecraft.world.level.chunk.status.ChunkStatus status) {}
            public void start() {} public void stop() {}
        };
        try (var level = new net.minecraft.server.level.ServerLevel(server,net.minecraft.Util.backgroundExecutor(),storage,
                new net.minecraft.world.level.storage.DerivedLevelData(server.getWorldData(),(net.minecraft.world.level.storage.ServerLevelData)helper.getLevel().getLevelData()),
                dimension,stem,progress,false,1234L,List.of(),false,null)) {
            // Fabric's test server disables structures globally. Enable them only in this private fixture.
            var optionsField = java.util.Arrays.stream(net.minecraft.world.level.StructureManager.class.getDeclaredFields())
                    .filter(field->field.getType()==net.minecraft.world.level.levelgen.WorldOptions.class).findFirst().orElseThrow();
            optionsField.setAccessible(true);
            optionsField.set(level.structureManager(),new net.minecraft.world.level.levelgen.WorldOptions(1234L,true,false));
            var target = level.getChunk(1,0,net.minecraft.world.level.chunk.status.ChunkStatus.CARVERS);
            var source = level.getChunk(0,0,net.minecraft.world.level.chunk.status.ChunkStatus.CARVERS);
            var structure = structure(helper,"minecraft:village_plains");
            // Empty in-memory templates give metadata footprints without altering the sentinels.
            var plotElement = net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement.single(
                    "minecraft-redux:village/plains/houses/clearance_fixture").apply(StructureTemplatePool.Projection.RIGID);
            var roadElement = net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement.single(
                    "minecraft-redux:village/plains/streets/clearance_fixture").apply(StructureTemplatePool.Projection.TERRAIN_MATCHING);
            var bounds = new BoundingBox(24,70,0,31,75,7);
            var piece = new PoolElementStructurePiece(level.getStructureManager(),plotElement,new BlockPos(24,70,0),0,
                    Rotation.NONE,bounds,LiquidSettings.APPLY_WATERLOGGING);
            var annex = new PoolElementStructurePiece(level.getStructureManager(),plotElement,new BlockPos(12,70,0),0,
                    Rotation.NONE,new BoundingBox(12,70,0,15,75,7),LiquidSettings.APPLY_WATERLOGGING);
            var roadPiece = new PoolElementStructurePiece(level.getStructureManager(),roadElement,new BlockPos(0,60,0),0,
                    Rotation.NONE,new BoundingBox(0,60,0,7,61,7),LiquidSettings.APPLY_WATERLOGGING);
            var start = new net.minecraft.world.level.levelgen.structure.StructureStart(structure,new ChunkPos(1,0),0,
                    new net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer(List.of(piece,annex,roadPiece)));
            target.setStartForStructure(structure,start);
            target.addReferenceForStructure(structure,new ChunkPos(1,0).toLong());
            source.addReferenceForStructure(structure,new ChunkPos(1,0).toLong());
            source.setBlockState(new BlockPos(8,70,0),Blocks.GOLD_BLOCK.defaultBlockState(),false);
            target.setBlockState(new BlockPos(24,70,0),Blocks.GOLD_BLOCK.defaultBlockState(),false);
            target.setBlockState(new BlockPos(20,70,0),Blocks.GOLD_BLOCK.defaultBlockState(),false);
            target.setBlockState(new BlockPos(24,71,0),Blocks.GRASS_BLOCK.defaultBlockState(),false);
            source.setBlockState(new BlockPos(0,73,0),Blocks.GRASS_BLOCK.defaultBlockState(),false);
            level.getChunk(0,0);
            helper.assertTrue(level.getBlockState(new BlockPos(8,70,0)).is(Blocks.OBSIDIAN),
                    "The feature originating outside the clearance must actually place blocks");
            helper.assertTrue(level.getChunk(1,0,net.minecraft.world.level.chunk.status.ChunkStatus.CARVERS).getBlockState(new BlockPos(24,70,0)).is(Blocks.GOLD_BLOCK),
                    "Feature writes crossing a chunk edge must leave the reserved structure untouched");
            var decorated = level.getChunk(1,0,net.minecraft.world.level.chunk.status.ChunkStatus.CARVERS);
            helper.assertTrue(decorated.getBlockState(new BlockPos(20,70,0)).is(Blocks.OBSIDIAN),
                    "Open ground between pieces must not be reserved by the structure's overall blending box");
            helper.assertTrue(decorated.getBlockState(new BlockPos(24,72,0)).is(Blocks.SHORT_GRASS),
                    "Low foliage must be able to grow in empty outdoor space within a piece footprint");
            helper.assertTrue(decorated.getBlockState(new BlockPos(24,71,0)).is(Blocks.GRASS_BLOCK),
                    "Allowing ground cover must not let it replace existing structure blocks");
            helper.assertTrue(level.getBlockState(new BlockPos(0,74,0)).isAir(),
                    "Real decoration must discover village road metadata and reject trees above its unprojected bounding box");
        }
        helper.succeed();
    }
}
