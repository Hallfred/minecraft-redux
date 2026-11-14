package com.haugen.redux;

import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import java.nio.file.*;
import java.util.*;

/** Opt-in read-only investigation. See scripts/diagnostics/surface-caves.gradle and docs/surface-cave-investigation.md. */
public class SurfaceCaveDiagnostics implements FabricGameTest {
    static final Path REPORT = reportFolder();
    private static Path reportFolder() {
        Path path = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().toAbsolutePath();
        while (path.getParent() != null && !Files.exists(path.resolve("build.gradle"))) path = path.getParent();
        return path.resolve("build/reports/surface-caves");
    }
    @net.minecraft.gametest.framework.GameTestGenerator
    public Collection<net.minecraft.gametest.framework.TestFunction> diagnostics() {
        String phase = System.getProperty("redux.surfaceCavePhase", "noise");
        if (!List.of("noise", "chunks", "survey").contains(phase)) throw new IllegalArgumentException("Expected noise, chunks or survey: " + phase);
        return List.of(new net.minecraft.gametest.framework.TestFunction("surface_cave_diagnostics", "surfacecaves." + phase,
                EMPTY_STRUCTURE, 1200, 1, true, helper -> {
                    try {
                        switch (phase) {
                            case "noise" -> measure(helper);
                            case "chunks" -> chunks(helper);
                            case "survey" -> survey(helper);
                        }
                    } catch (Exception exception) { throw new RuntimeException("Surface cave diagnostic " + phase, exception); }
                }));
    }
    record Point(int x, int z, int y, double depth, String biome, String surface, double mountains, double riverDistance) {}
    record Transect(long seed, String preset, int land, int exposedCaves, int uncorrectedCaves, Map<String,Integer> caves,
                    Map<String,Integer> countsAtOffsets, Map<String,Integer> categories, List<Point> examples) {}
    static String id(Holder<Biome> biome) { return biome.unwrapKey().orElseThrow().location().toString(); }
    static boolean cave(String name) { return name.contains(":cave/") || name.equals("minecraft:lush_caves") || name.equals("minecraft:dripstone_caves") || name.equals("minecraft:deep_dark"); }
    static Climate.TargetPoint depth(Climate.TargetPoint p, float depth) {
        return new Climate.TargetPoint(p.temperature(),p.humidity(),p.continentalness(),p.erosion(),Climate.quantizeCoord(depth),p.weirdness());
    }
    public void measure(GameTestHelper helper) throws Exception {
        if (!System.getProperty("redux.surfaceCavePhase", "noise").equals("noise")) { helper.succeed(); return; }
        Files.createDirectories(REPORT);
        var registry = helper.getLevel().registryAccess();
        var reports = new ArrayList<Transect>();
        for (String preset : List.of("normal", "large_biomes", "amplified")) {
            var key = ResourceKey.create(Registries.WORLD_PRESET, net.minecraft.resources.ResourceLocation.withDefaultNamespace(preset));
            var generator = (NoiseBasedChunkGenerator) registry.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(key).createWorldDimensions().overworld();
            var source = (MultiNoiseBiomeSource)generator.getBiomeSource();
            String settingsName = preset.equals("normal")?"overworld":preset;
            var settings = registry.registryOrThrow(Registries.NOISE_SETTINGS).getOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS,MinecraftRedux.id("continents_"+settingsName)));
            for (long seed : new long[]{1,8675309,-2026}) {
                var state = RandomState.create(settings,registry.lookupOrThrow(Registries.NOISE),seed);
                var model = com.haugen.redux.worldgen.continent.ContinentalDensity.model(state);
                int land=0,exposed=0,uncorrected=0;
                Map<String,Integer> caves=new TreeMap<>(), heights=new TreeMap<>(), categories=new TreeMap<>();
                List<Point> examples=new ArrayList<>();
                for (int gx=-20;gx<=20;gx++) for(int gz=-24;gz<=24;gz++) {
                    int x=gx*256,z=gz*256;
                    var geography=model.sample(x,z);
                    if(geography.continentalness()<-.11)continue;
                    int y=generator.getBaseHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,LevelHeightAccessor.create(-64,384),state);
                    if(y<64)continue;
                    land++;
                    var climate=state.sampler().sample(x>>2,(y+1)>>2,z>>2);
                    String raw=id(source.getNoiseBiome(climate));
                    String actual=id(source.getNoiseBiome(x>>2,(y+1)>>2,z>>2,state.sampler()));
                    if(cave(raw))uncorrected++;
                    if(cave(raw)&&examples.stream().filter(e->e.biome().equals(raw)).count()<4)
                        examples.add(new Point(x,z,y,Climate.unquantizeCoord(climate.depth()),raw,id(source.getNoiseBiome(depth(climate,0))),geography.mountains(),geography.riverDistance()));
                    String surface=id(source.getNoiseBiome(depth(climate,0)));
                    boolean isCave=cave(actual);
                    String category=geography.riverDistance()<120?"river":geography.mountains()>.35?"mountain":"other";
                    categories.merge(category+"_land",1,Integer::sum);
                    if(isCave){
                        exposed++; caves.merge(actual,1,Integer::sum);categories.merge(category+"_cave",1,Integer::sum);
                        if(examples.stream().filter(e->e.biome().equals(actual)).count()<4) examples.add(new Point(x,z,y,Climate.unquantizeCoord(climate.depth()),actual,surface,geography.mountains(),geography.riverDistance()));
                    }
                    for(int offset:new int[]{1,8,16,32,64}) {
                        String at=id(source.getNoiseBiome(x>>2,(y+offset)>>2,z>>2,state.sampler()));
                        if(cave(at)) heights.merge("ground+"+offset,1,Integer::sum);
                    }
                }
                var report=new Transect(seed,preset,land,exposed,uncorrected,caves,heights,categories,examples); reports.add(report);
                MinecraftRedux.LOGGER.info("Surface cave probe {} seed={}: {}/{} exposed, {}, categories={}, air={}",preset,seed,exposed,land,caves,categories,heights);
                Files.writeString(REPORT.resolve("noise-surfaces.json"),new GsonBuilder().setPrettyPrinting().create().toJson(reports));
            }
        }
        helper.succeed();
    }

    record Stage(int minimumY, int maximumY, Map<String,Integer> biomes, int caveFeet, int caveHead, int caveAbove16, int changedSurfaceClimate) {}
    record Case(long seed, String preset, String target, int x, int z, Map<String,Stage> stages,
                Map<String,Integer> exposedMaterials, int unexpectedDecorations, Map<String,Integer> surfaceBiomesAbsentAtGround,
                Map<String,Integer> skyAt32, Map<String,Integer> expectedSpawns, Map<String,Integer> actualSpawns, List<String> ineligibleStructures, Map<String,Integer> orchidBiomeFilterDecisions) {}
    public void chunks(GameTestHelper helper) throws Exception {
        if (!System.getProperty("redux.surfaceCavePhase", "noise").equals("chunks")) { helper.succeed(); return; }
        Files.createDirectories(REPORT);
        var registry=helper.getLevel().registryAccess();
        var results=new ArrayList<Case>();
        for(long seed:new long[]{1,8675309,-2026}) {
            var generator=(NoiseBasedChunkGenerator)registry.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL).createWorldDimensions().overworld();
            var settings=registry.registryOrThrow(Registries.NOISE_SETTINGS).getOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS,MinecraftRedux.id("continents_overworld")));
            var state=RandomState.create(settings,registry.lookupOrThrow(Registries.NOISE),seed);
            var source=(MultiNoiseBiomeSource)generator.getBiomeSource();
            var targets=new LinkedHashMap<String,BlockPos>();
            for(int ring=0;ring<=50 && targets.size()<5;ring++)for(int dx=-ring;dx<=ring;dx++)for(int dz=-ring;dz<=ring;dz++){
                if(Math.max(Math.abs(dx),Math.abs(dz))!=ring)continue;
                int x=dx*192,z=dz*192;
                var climate=state.sampler().sample(x>>2,24,z>>2);
                String name=id(source.getNoiseBiome(depth(climate,0)));
                if(!List.of("minecraft-redux:marsh","minecraft-redux:bamboo_wetlands","minecraft-redux:calanchi","minecraft-redux:tropical_basin","minecraft:plains").contains(name)||targets.containsKey(name))continue;
                int y=generator.getBaseHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,LevelHeightAccessor.create(-64,384),state);
                if(y>=80&&y<=135)targets.put(name,new BlockPos(x,y,z));
            }
            if(seed==1)targets.put("photographed_bamboo_border",new BlockPos(1016,120,3312));
            for(var target:targets.entrySet()) {
                long useSeed=target.getKey().equals("photographed_bamboo_border")?-1845339229783804515L:seed;
                try(var world=world(helper,generator,useSeed)){
                    results.add(examine(world,generator,target.getValue(),useSeed,"normal",target.getKey()));
                }
                Files.writeString(REPORT.resolve("chunk-stages.json"),new GsonBuilder().setPrettyPrinting().create().toJson(results));
            }
        }
        profile(helper);
        var noiseReports=new com.google.gson.Gson().fromJson(Files.readString(REPORT.resolve("noise-surfaces.json")),Transect[].class);
        for(var scan:noiseReports) {
            if(!scan.preset().equals("amplified")||scan.seed()!=1)continue;
            var generator=(NoiseBasedChunkGenerator)registry.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.AMPLIFIED).createWorldDimensions().overworld();
            var done=new HashSet<String>();
            for(var point:scan.examples())if(done.add(point.biome())&&point.biome().contains(":cave/")) {
                try(var world=world(helper,generator,scan.seed())){
                    results.add(examine(world,generator,new BlockPos(point.x(),point.y(),point.z()),scan.seed(),"amplified",point.biome()));
                }
                Files.writeString(REPORT.resolve("chunk-stages.json"),new GsonBuilder().setPrettyPrinting().create().toJson(results));
            }
        }
        helper.succeed();
    }
    static Case examine(ServerLevel world,NoiseBasedChunkGenerator generator,BlockPos at,long seed,String preset,String target) {
        var origin=new ChunkPos(at);
        Map<String,Stage> stages=new LinkedHashMap<>();
        var source=(MultiNoiseBiomeSource)generator.getBiomeSource();
        var sampler=world.getChunkSource().randomState().sampler();
        var manager=world.getBiomeManager().withDifferentSource((x,y,z)->source.getNoiseBiome(x,y,z,sampler));
        Map<Long,Integer> groundBefore=new HashMap<>();
        for(var status:List.of(ChunkStatus.NOISE,ChunkStatus.SURFACE,ChunkStatus.CARVERS)) {
            var chunk=world.getChunkSource().getChunk(origin.x,origin.z,status,true);
            int min=320,max=-64,feet=0,head=0,above16=0,different=0;
            Map<String,Integer> biomes=new TreeMap<>();
            for(int x=origin.getMinBlockX();x<=origin.getMaxBlockX();x++)for(int z=origin.getMinBlockZ();z<=origin.getMaxBlockZ();z++) {
                int y=chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x&15,z&15)+1;
                if(status==ChunkStatus.NOISE)groundBefore.put(ChunkPos.asLong(x,z),y);
                min=Math.min(min,y);max=Math.max(max,y);
                String biome=id(manager.getBiome(new BlockPos(x,y+1,z)));
                String expected=id(source.getNoiseBiome(depth(sampler.sample(x>>2,0,z>>2),0)));
                biomes.merge(biome,1,Integer::sum);
                if(cave(biome))feet++;
                if(cave(id(manager.getBiome(new BlockPos(x,y+3,z)))))head++;
                if(cave(id(manager.getBiome(new BlockPos(x,y+16,z)))))above16++;
                if(!biome.equals(expected))different++;
            }
            stages.put(status.toString(),new Stage(min,max,biomes,feet,head,above16,different));
        }
        for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)world.getChunk(origin.x+dx,origin.z+dz);
        Map<String,Integer> materials=new TreeMap<>(),skip=new TreeMap<>(),sky=new TreeMap<>(),expectedSpawn=new TreeMap<>(),actualSpawn=new TreeMap<>();
        List<String> lostStructures=new ArrayList<>();
        Set<String> intendedSurface=new TreeSet<>(),seenSurface=new TreeSet<>();
        int totalCave=0,headCave=0,highCave=0,min=320,max=-64,changed=0,decorations=0;
        Map<String,Integer> finalBiomes=new TreeMap<>(), filterDecisions=new TreeMap<>();
        for(int x=origin.getMinBlockX();x<=origin.getMaxBlockX();x++)for(int z=origin.getMinBlockZ();z<=origin.getMaxBlockZ();z++) {
            int y=world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
            while(y>-63){var b=world.getBlockState(new BlockPos(x,y-1,z));if(geological(b))break;y--;}
            min=Math.min(min,y);max=Math.max(max,y);
            var pos=new BlockPos(x,y+1,z);
            var actual=world.getBiome(pos);String biome=id(actual);finalBiomes.merge(biome,1,Integer::sum);seenSurface.add(biome);
            var expected=source.getNoiseBiome(depth(sampler.sample(x>>2,0,z>>2),0));String wanted=id(expected);intendedSurface.add(wanted);
            if(!wanted.equals(biome))changed++;
            if(cave(biome))totalCave++;
            if(wanted.equals("minecraft-redux:bamboo_wetlands")) {
                var placed=world.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).get(MinecraftRedux.id("swamp/orchid/flowers"));
                var context=new net.minecraft.world.level.levelgen.placement.PlacementContext(world,generator,Optional.of(placed));
                boolean accepted=net.minecraft.world.level.levelgen.placement.BiomeFilter.biome().getPositions(context,net.minecraft.util.RandomSource.create(0),pos.below()).findAny().isPresent();
                filterDecisions.merge(accepted?"accepted":"rejected",1,Integer::sum);
            }
            if(cave(id(world.getBiome(pos.above(2)))))headCave++;
            if(cave(id(world.getBiome(pos.above(15)))))highCave++;
            materials.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(world.getBlockState(pos.below(2)).getBlock()).toString(),1,Integer::sum);
            if(world.canSeeSky(pos.above(31)))sky.merge(id(world.getBiome(pos.above(31))),1,Integer::sum);
            for(int dy=-1;dy<=12;dy++) {
                var p=new BlockPos(x,y+dy,z);var b=world.getBlockState(p);
                if((b.is(net.minecraft.world.level.block.Blocks.BLACKSTONE)||b.is(net.minecraft.world.level.block.Blocks.MOSS_BLOCK)||b.is(net.minecraft.world.level.block.Blocks.MUD)||b.is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK))&&world.canSeeSky(p.above()))decorations++;
            }
            expected.value().getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.CREATURE).unwrap().forEach(mob->expectedSpawn.merge(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.type).toString(),1,Integer::sum));
            actual.value().getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.CREATURE).unwrap().forEach(mob->actualSpawn.merge(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.type).toString(),1,Integer::sum));
            for(var structure:world.registryAccess().registryOrThrow(Registries.STRUCTURE).entrySet()) {
                if(structure.getValue().biomes().contains(expected)&&!structure.getValue().biomes().contains(actual)&&!lostStructures.contains(structure.getKey().location().toString()))lostStructures.add(structure.getKey().location().toString());
            }
        }
        for (String intended : intendedSurface) if (!seenSurface.contains(intended)) skip.put(intended, 1);
        stages.put("full",new Stage(min,max,finalBiomes,totalCave,headCave,highCave,changed));
        var result=new Case(seed,preset,target,origin.getMinBlockX(),origin.getMinBlockZ(),stages,materials,decorations,skip,sky,expectedSpawn,actualSpawn,lostStructures,filterDecisions);
        MinecraftRedux.LOGGER.info("Cave chunk probe {} {} seed={} at {},{}: stages={}, surface={}, missing={}",preset,target,seed,origin.x,origin.z,stages,materials,skip);
        return result;
    }
    static ServerLevel world(GameTestHelper helper,NoiseBasedChunkGenerator generator,long seed)throws Exception {
        var method=CustomBiomeAuditGameTests.class.getDeclaredMethod("world",GameTestHelper.class,NoiseBasedChunkGenerator.class,long.class);
        method.setAccessible(true);return (ServerLevel)method.invoke(null,helper,generator,seed);
    }

    record SurfaceDiscovery(int x,int y,int z,String biome,double seededStrength,int predictedFloor) {}
    record Survey(long seed,int chunks,int columns,int noiseCaves,int surfaceCaves,int newlyExposed,int cutMoreThan16,
                  int deliberateDiscoveries,List<SurfaceDiscovery> remainingExamples,Map<String,Integer> newCavesBySurface,Map<String,Integer> allSurfaceBiomes) {}
    public void survey(GameTestHelper helper)throws Exception {
        if(!System.getProperty("redux.surfaceCavePhase","noise").equals("survey")){helper.succeed();return;}
        Files.createDirectories(REPORT);
        List<Survey> reports=new ArrayList<>();
        var generator=(NoiseBasedChunkGenerator)helper.getLevel().registryAccess().registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL).createWorldDimensions().overworld();
        for(long seed:new long[]{1,8675309,-2026})try(var level=world(helper,generator,seed)) {
            var sampler=level.getChunkSource().randomState().sampler();
            var source=(MultiNoiseBiomeSource)generator.getBiomeSource();
            var model=com.haugen.redux.worldgen.continent.ContinentalDensity.model(level.getChunkSource().randomState());
            var manager=level.getBiomeManager().withDifferentSource((x,y,z)->source.getNoiseBiome(x,y,z,sampler));
            int chunks=0,columns=0,noiseCaves=0,surfaceCaves=0,newly=0,cuts=0,deliberate=0;
            List<SurfaceDiscovery> remaining=new ArrayList<>();
            Map<String,Integer> changes=new TreeMap<>(),surfaceBiomes=new TreeMap<>();
            for(int gx=-5;gx<=5;gx++)for(int gz=-6;gz<=6;gz++) {
                int x0=gx*768,z0=gz*768;
                if(model.sample(x0,z0).continentalness()<-.11)continue;
                var chunk=level.getChunkSource().getChunk(x0>>4,z0>>4,ChunkStatus.NOISE,true);
                int[] heights=new int[256];boolean[] oldCaves=new boolean[256];
                for(int x=0;x<16;x++)for(int z=0;z<16;z++) {
                    int i=x*16+z,y=chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z)+1;heights[i]=y;
                    oldCaves[i]=cave(id(manager.getBiome(new BlockPos(x0+x,y+1,z0+z))));
                }
                chunk=level.getChunkSource().getChunk(x0>>4,z0>>4,ChunkStatus.SURFACE,true);chunks++;
                boolean recorded=false;
                for(int x=0;x<16;x++)for(int z=0;z<16;z++) {
                    int i=x*16+z;if(heights[i]<64)continue;
                    int y=chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z)+1;
                    String actual=id(manager.getBiome(new BlockPos(x0+x,Math.max(y,63)+1,z0+z)));
                    String expected=id(source.getNoiseBiome(depth(sampler.sample((x0+x)>>2,0,(z0+z)>>2),0)));
                    boolean exposed=cave(actual);columns++;
                    if(oldCaves[i])noiseCaves++;
                    if(exposed){
                        surfaceCaves++;
                        double strength=0;
                        // Account for the few blocks of horizontal biome zoom around a discovery's rim.
                        for(int dx=-8;dx<=8;dx+=8)for(int dz=-8;dz<=8;dz+=8)
                            strength=Math.max(strength,model.exposedCaveStrength(x0+x+dx,z0+z+dz));
                        if(strength>0)deliberate++;
                        if(!recorded){
                            remaining.add(new SurfaceDiscovery(x0+x,y,z0+z,actual,strength,
                                    com.haugen.redux.worldgen.continent.ContinentalClimate.seed(sampler).surface(source).surfaceHeight((x0+x)>>2,(z0+z)>>2)));
                            recorded=true;
                        }
                    }
                    if(heights[i]-y>16)cuts++;
                    if(exposed&&!oldCaves[i]){newly++;changes.merge(expected,1,Integer::sum);}
                    surfaceBiomes.merge(actual,1,Integer::sum);
                }
            }
            var row=new Survey(seed,chunks,columns,noiseCaves,surfaceCaves,newly,cuts,deliberate,remaining,changes,surfaceBiomes);reports.add(row);
            MinecraftRedux.LOGGER.info("Surface cave survey seed={}: {} chunks, {} dry columns, noise={}, surface={}, deliberate={}, new={}, cuts>16={}, remaining={}",seed,chunks,columns,noiseCaves,surfaceCaves,deliberate,newly,cuts,remaining);
            Files.writeString(REPORT.resolve("surface-survey.json"),new GsonBuilder().setPrettyPrinting().create().toJson(reports));
        }
        helper.succeed();
    }

    static boolean geological(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)||state.is(net.minecraft.tags.BlockTags.DIRT)
            ||state.is(net.minecraft.tags.BlockTags.SAND)||state.is(net.minecraft.tags.BlockTags.TERRACOTTA)
            ||state.is(net.minecraft.world.level.block.Blocks.GRAVEL)||state.is(net.minecraft.world.level.block.Blocks.CLAY)
            ||state.is(net.minecraft.world.level.block.Blocks.SANDSTONE)||state.is(net.minecraft.world.level.block.Blocks.SMOOTH_SANDSTONE)
            ||state.is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK)||state.is(net.minecraft.world.level.block.Blocks.PACKED_ICE)
            ||state.is(net.minecraft.world.level.block.Blocks.BLUE_ICE)||state.is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK)
            ||state.is(net.minecraft.world.level.block.Blocks.BLACKSTONE)||state.is(net.minecraft.world.level.block.Blocks.SMOOTH_BASALT)
            ||net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(MinecraftRedux.MOD_ID)
                &&state.isSolid()&&!state.is(net.minecraft.tags.BlockTags.LOGS)&&!state.is(net.minecraft.tags.BlockTags.LEAVES)
                &&!(state.getBlock() instanceof net.minecraft.world.level.block.BushBlock);
    }
    record Layer(int y,double rawTerrainDepth,double correctedBiomeDepth,String uncorrectedBiome,String actualBiome) {}
    record Profile(long seed,int x,int z,int originalGround,int shapedGround,List<Layer> layers) {}
    static void profile(GameTestHelper helper)throws Exception {
        var generator=(NoiseBasedChunkGenerator)helper.getLevel().registryAccess().registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL).createWorldDimensions().overworld();
        long seed=-1845339229783804515L;
        int x=1016,z=3312;
        try(var level=world(helper,generator,seed)) {
            var sampler=level.getChunkSource().randomState().sampler();
            var source=(MultiNoiseBiomeSource)generator.getBiomeSource();
            var manager=level.getBiomeManager().withDifferentSource((qx,qy,qz)->source.getNoiseBiome(qx,qy,qz,sampler));
            var chunk=level.getChunkSource().getChunk(x>>4,z>>4,ChunkStatus.NOISE,true);
            int before=chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x&15,z&15)+1;
            chunk=level.getChunkSource().getChunk(x>>4,z>>4,ChunkStatus.SURFACE,true);
            int after=chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x&15,z&15)+1;
            List<Layer> layers=new ArrayList<>();
            for(int y=32;y<=176;y++) {
                var climate=sampler.sample(x>>2,y>>2,z>>2);
                layers.add(new Layer(y,Climate.unquantizeCoord(climate.depth()),com.haugen.redux.worldgen.continent.ContinentalClimate.seed(sampler).surface(source).depth(x>>2,y>>2,z>>2),id(source.getNoiseBiome(climate)),id(manager.getBiome(new BlockPos(x,y,z)))));
            }
            Files.writeString(REPORT.resolve("screenshot-column.json"),new GsonBuilder().setPrettyPrinting().create().toJson(new Profile(seed,x,z,before,after,layers)));
        }
    }
}
