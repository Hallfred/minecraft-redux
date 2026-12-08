package com.haugen.redux.datagen;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxBiomes;
import com.haugen.redux.worldgen.AncientRoutes;
import com.haugen.redux.worldgen.SurfaceClimate;
import com.haugen.redux.worldgen.continent.ContinentalClimate;
import com.haugen.redux.worldgen.continent.ContinentalDensity;
import com.haugen.redux.worldgen.continent.ContinentalModel;
import com.haugen.redux.worldgen.continent.ContinentalManorPlacement;
import com.haugen.redux.worldgen.continent.ContinentalOutpostPlacement;
import com.haugen.redux.worldgen.continent.ContinentalPlacementAccess;
import com.haugen.redux.worldgen.continent.ContinentalStrongholds;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.TreeMap;

/** Continental geography checks with optional high-resolution survey maps. */
final class ContinentalValidation {
    static void verify(Path reports, RegistryAccess registries, StructureTemplateManager templates, boolean fullSurvey) {
        var presets = registries.registryOrThrow(Registries.WORLD_PRESET);
        var allSeen = new HashSet<net.minecraft.resources.ResourceLocation>();
        for (long seed : new long[]{1, 8675309, -2026}) {
            var generator = (NoiseBasedChunkGenerator) presets.getOrThrow(WorldPresets.NORMAL).createWorldDimensions().overworld();
            var key = ResourceKey.create(Registries.NOISE_SETTINGS, MinecraftRedux.id("continents_overworld"));
            var state = RandomState.create(registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(key).value(),
                    registries.lookupOrThrow(Registries.NOISE), seed);
            var model = ContinentalDensity.model(state);
            require(model != null, "Continental seed binding did not run");
            var fresh = new ContinentalModel(seed, model.settings());
            verifyMountainHeights(model, generator, state, seed);
            verifyRiverWater(model, generator, state);
            var normalSurface = surface(generator, state);
            verifyIllagerRegion(registries, generator, state, templates, seed, fullSurvey);
            for (int z = -16000; z <= 16000; z += 256)
                require(model.sample(model.settings().spacingX() / 2, z).mainlandDistance() < -model.settings().oceanGap() * 0.3,
                        "Neighboring major continents merged across their ocean corridor");
            var stronghold = registries.registryOrThrow(Registries.STRUCTURE)
                    .get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("stronghold"));
            var placement = new ContinentalStrongholds(model, generator.getBiomeSource(), state.sampler(), stronghold);
            for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) {
                var continent = model.continent(cx, cz);
                int[] zones = new int[5];
                for (int dx = (int) -continent.radiusX(); dx <= continent.radiusX(); dx += 256)
                    for (int dz = (int) -continent.radiusZ(); dz <= continent.radiusZ(); dz += 256) {
                        var region = model.sample((int) continent.centerX() + dx, (int) continent.centerZ() + dz);
                        if (region.continentalness() <= 0 || !region.continent().equals(continent)) continue;
                        double t = region.temperature();
                        zones[t < -0.45 ? 0 : t < -0.15 ? 1 : t < 0.2 ? 2 : t < 0.55 ? 3 : 4]++;
                    }
                require(java.util.Arrays.stream(zones).allMatch(count -> count >= 12), "Continent lacks a meaningful climate zone: " + java.util.Arrays.toString(zones));
                int x = (int) (continent.centerX() + continent.radiusX() * 0.40);
                double north = model.sample(x, (int) (continent.centerZ() - continent.radiusZ() * 0.75)).temperature();
                double south = model.sample(x, (int) (continent.centerZ() + continent.radiusZ() * 0.75)).temperature();
                require(north + 0.6 < south, "North/south climate direction reversed: " + seed + " " + continent);
                var pos = placement.getPotentialStructureChunk(seed, (int) continent.centerX() >> 4, (int) continent.centerZ() >> 4);
                var site = model.sample(pos.getMiddleBlockX(), pos.getMiddleBlockZ());
                require(site.mainlandDistance() > 500 && site.temperature() < -0.25, "Stronghold lost cold mainland site");
                require(placement.getPotentialStructureChunk(seed, pos.x, pos.z).equals(pos), "Stronghold candidate does not own its cell");
                require(placement.isStructureChunk(net.minecraft.world.level.chunk.ChunkGeneratorStructureState.createForNormal(
                        state, seed, generator.getBiomeSource(), registries.lookupOrThrow(Registries.STRUCTURE_SET)), pos.x, pos.z),
                        "Stronghold placement disagrees with locate");
                // Check real structure starts, including Redux's existing terrain safeguards and portal-room retry loop.
                var context = new net.minecraft.world.level.levelgen.structure.Structure.GenerationContext(registries, generator,
                        generator.getBiomeSource(), state, null, seed, pos, LevelHeightAccessor.create(-64, 384), stronghold.biomes()::contains);
                var result = stronghold.findValidGenerationPoint(context);
                require(result.isPresent(), "Continental stronghold failed at " + pos + " seed=" + seed);
                require(result.orElseThrow().getPiecesBuilder().build().pieces().stream().anyMatch(piece ->
                        piece instanceof net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.PortalRoom), "Stronghold lost its portal room");
            }
            var climate = fullSurvey ? new BufferedImage(512, 512, BufferedImage.TYPE_INT_RGB) : null;
            var biomes = fullSurvey ? new BufferedImage(512, 512, BufferedImage.TYPE_INT_RGB) : null;
            var seen = new java.util.TreeSet<String>();
            int oceanColumns = 0, landColumns = 0, lakeColumns = 0;
            long start = System.nanoTime();
            // Terrain assertions use the same 8×8 grid in both modes.
            int stride = fullSurvey ? 1 : 64;
            for (int pz = 0; pz < 512; pz += stride) for (int px = 0; px < 512; px += stride) {
                int x = (px - 256) * 64, z = (pz - 256) * 64;
                var sample = model.sample(x, z);
                if ((px & 63) == 0 && (pz & 63) == 0) {
                    require(sample.equals(fresh.sample(x, z)), "Generation order changed geography");
                    var point = state.sampler().sample(x >> 2, 16, z >> 2);
                    require(Math.abs(net.minecraft.world.level.biome.Climate.unquantizeCoord(point.continentalness()) - sample.continentalness()) < 0.001,
                            "Biome and terrain geography disagree");
                    int floor = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, LevelHeightAccessor.create(-64, 384), state);
                    if (sample.continentalness() < -0.5 && sample.continentalness() >= -1) { require(floor < 63, "Ocean mask produced dry land at " + x + "," + z + " floor=" + floor); oceanColumns++; }
                    if (sample.continentalness() > 0.2 && sample.riverDistance() > 200) {
                        // Vanilla/Redux erosion and underground rivers may open a low depression to the sky.
                        if (floor > 63) landColumns++;
                        else lakeColumns++;
                    }
                }
                if (!fullSurvey) continue;
                var biome = normalSurface.surfaceBiome(x >> 2, z >> 2);
                var id = biome.unwrapKey().orElseThrow().location();
                allSeen.add(id); seen.add(id.toString());
                int color;
                if (sample.continentalness() < -0.11 && sample.continentalness() > -1.05) color = Color.HSBtoRGB(0.59F, 0.70F, (float) (0.4 + (sample.continentalness() + 1) * 0.3));
                else if (sample.riverDistance() < 45) color = 0x359fd9;
                else color = Color.HSBtoRGB((float) (0.65 - (sample.temperature() + 1) * 0.325),
                            (float) (0.35 + (1 - sample.humidity()) * 0.22), (float) (0.95 - sample.mountains() * 0.42));
                climate.setRGB(px, pz, color);
                biomes.setRGB(px, pz, Color.HSBtoRGB((id.hashCode() & 0xffff) / 65536F, 0.5F, 0.85F));
            }
            require(oceanColumns > 5 && landColumns > 5, "Insufficient real terrain columns");
            require(lakeColumns <= Math.max(2, (landColumns + lakeColumns) / 5), "Most modeled mainland became ocean");
            var spawn = state.sampler().findSpawnPosition();
            var spawnSample = model.sample(spawn.getX(), spawn.getZ());
            require(spawnSample.continentalness() > 0 && Math.abs(spawnSample.temperature()) < 0.4, "Spawn did not prefer temperate mainland");
            if (fullSurvey) {
                try {
                    Files.createDirectories(reports);
                    ImageIO.write(climate, "png", reports.resolve("climate-" + seed + ".png").toFile());
                    ImageIO.write(biomes, "png", reports.resolve("biomes-" + seed + ".png").toFile());
                    Files.writeString(reports.resolve("biomes-" + seed + ".txt"), String.join("\n", seen));
                } catch (java.io.IOException exception) { throw new java.io.UncheckedIOException(exception); }
                MinecraftRedux.LOGGER.info("Continental survey seed={} sampled {} biomes; maps {} ({} ms)",
                        seed, seen.size(), reports, (System.nanoTime() - start) / 1_000_000);
                surveyRegions(reports, normalSurface, model, seed, inlandRunLength(normalSurface, model));
            }
            MinecraftRedux.LOGGER.info("Validated continents seed={}: {} ocean/{} land columns, 9 strongholds",
                    seed, oceanColumns, landColumns);
        }
        var source = presets.getOrThrow(WorldPresets.NORMAL).createWorldDimensions().overworld().getBiomeSource();
        for (var biome : ReduxBiomes.keys()) require(source.possibleBiomes().stream().anyMatch(holder -> holder.is(biome)),
                "Redux biome missing from continental climate palette: " + biome.location());
        if (fullSurvey) {
            MinecraftRedux.LOGGER.info("Continental maps sampled {} distinct biomes; regional Redux biomes absent from these samples: {}",
                    allSeen.size(), ReduxBiomes.keys().stream().filter(key -> !allSeen.contains(key.location())).map(ResourceKey::location).toList());
        }
    }

    private static void verifyIllagerRegion(RegistryAccess registries, NoiseBasedChunkGenerator generator, RandomState state,
                                            StructureTemplateManager templates, long seed, boolean fullSurvey) {
        var sets = registries.lookupOrThrow(Registries.STRUCTURE_SET);
        var placementState = ChunkGeneratorStructureState.createForNormal(state, seed, generator.getBiomeSource(), sets);
        var heights = LevelHeightAccessor.create(-64, 384);
        ((ContinentalPlacementAccess) placementState).redux$configureContinentalStructures(generator, registries, templates, heights);
        verifyAncientRoutes(((ContinentalPlacementAccess) placementState).redux$ancientRoutes(),
                AncientRoutes.create(placementState, generator, registries, templates, heights), seed);
        var placement = placementState.possibleStructureSets().stream().map(holder -> holder.value().placement())
                .filter(ContinentalManorPlacement.class::isInstance).map(ContinentalManorPlacement.class::cast)
                .findFirst().orElseThrow();
        var site = placement.siteAt(0, 0);
        MinecraftRedux.LOGGER.info("Continental manor seed={}: {}", seed, site);
        if (fullSurvey) {
            var missingManors = new java.util.ArrayList<ChunkPos>();
            for (int cellX = -1; cellX <= 1; cellX++) for (int cellZ = -1; cellZ <= 1; cellZ++) {
                var surveyed = placement.siteAt(cellX * placement.spacingX(), cellZ * placement.spacingZ());
                if (surveyed.isEmpty()) missingManors.add(new ChunkPos(cellX, cellZ));
            }
            MinecraftRedux.LOGGER.info("Continental illager survey seed={}: {}/9 cells omit the Manor and its outpost ring: {}",
                    seed, missingManors.size(), missingManors);
        }
        if (site.isPresent()) {
            var pos = site.get();
            var villages = sets.getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET,
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("villages")));
            require(placement.siteAt(pos.x, pos.z).equals(site) && placement.isStructureChunk(placementState, pos.x, pos.z),
                    "Manor site disagrees with continental placement");
            require(!placementState.hasStructureChunkInRange(villages, pos.x, pos.z, ContinentalManorPlacement.VILLAGE_SEPARATION_CHUNKS),
                    "Manor overlaps a village placement zone");
            var outpostSet = placementState.possibleStructureSets().stream().map(holder -> holder.value())
                    .filter(set -> set.placement() instanceof ContinentalOutpostPlacement).findFirst().orElseThrow();
            var outposts = (ContinentalOutpostPlacement) outpostSet.placement();
            var accepted = new HashSet<ChunkPos>();
            var candidateBiomes = new java.util.TreeMap<String, Integer>();
            var climate = surface(generator, state);
            int validStarts = 0;
            int ringCells = 1_930 / (outposts.spacing() * 16) + 1;
            for (int dx = -ringCells; dx <= ringCells; dx++) for (int dz = -ringCells; dz <= ringCells; dz++) {
                var candidate = outposts.getPotentialStructureChunk(seed, pos.x + dx * outposts.spacing(), pos.z + dz * outposts.spacing());
                if (!outposts.isStructureChunk(placementState, candidate.x, candidate.z) || !accepted.add(candidate)) continue;
                candidateBiomes.merge(climate.surfaceBiome(candidate.getMiddleBlockX() >> 2, candidate.getMiddleBlockZ() >> 2)
                        .getRegisteredName(), 1, Integer::sum);

                double distance = Math.hypot((candidate.x - pos.x) * 16.0, (candidate.z - pos.z) * 16.0);
                require(distance >= 570 && distance <= 1_930, "Outpost escaped its regional ring");
                require(!placementState.hasStructureChunkInRange(villages, candidate.x, candidate.z, 12),
                        "Outpost overlaps a village placement zone");
                for (var entry : outpostSet.structures()) {
                    var structure = entry.structure().value();
                    var context = new net.minecraft.world.level.levelgen.structure.Structure.GenerationContext(registries, generator,
                            generator.getBiomeSource(), state, templates, seed, candidate, heights, structure.biomes()::contains);
                    if (structure.findValidGenerationPoint(context).isPresent()) {
                        validStarts++;
                        break;
                    }
                }
            }
            require(!accepted.isEmpty(), "No outpost candidates around the sampled Manor");
            MinecraftRedux.LOGGER.info("Continental outposts seed={}: {} candidates, {} valid layouts",
                    seed, accepted.size(), validStarts);
            require(validStarts > 0, "No viable outposts for seed " + seed + " across " + candidateBiomes);
        }
    }

    private static void verifyAncientRoutes(AncientRoutes routes, AncientRoutes replay, long seed) {
        require(routes != null && replay != null, "Ancient routes are unavailable on the continental preset");
        int side = AncientRoutes.REGION_CHUNKS;
        int found = 0;
        int cairns = 0;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            var route = routes.routeAt(new ChunkPos(x * side, z * side)).orElse(null);
            if (route == null) continue;
            found++;
            require(!route.first().chunk().equals(route.second().chunk()), "A route linked a landmark to itself");
            int count = 0;
            for (var paving : route.paving().entrySet()) {
                var chunk = new ChunkPos(paving.getKey());
                require(Math.floorDiv(chunk.x, side) == x && Math.floorDiv(chunk.z, side) == z,
                        "Ancient paving escaped its planning region");
                require(routes.routeAt(chunk).orElseThrow() == route, "Chunks disagree about their ancient route");
                require(paving.getValue().stream().allMatch(pos -> new ChunkPos(pos).equals(chunk)),
                        "Ancient paving would write to a neighboring chunk");
                count += paving.getValue().size();
            }
            require(count < side * side / 2, "Ancient paving covers too much of its region");
            for (var entry : route.markers().entrySet()) {
                var chunk = new ChunkPos(entry.getKey());
                var paving = route.paving().getOrDefault(entry.getKey(), java.util.List.of());
                for (var marker : entry.getValue()) {
                    if (marker.cairn()) cairns++;
                    var base = marker.trail().relative(marker.side(), 2);
                    var along = marker.side().getClockWise();
                    require(paving.contains(marker.trail())
                                    && new ChunkPos(base.relative(along)).equals(chunk)
                                    && new ChunkPos(base.relative(along.getOpposite())).equals(chunk),
                            "Ancient route marker lacks paving or crosses a chunk edge");
                }
            }
            if (found == 1) {
                var replanned = replay.routeAt(new ChunkPos(x * side + side - 1, z * side + side - 1)).orElseThrow();
                require(replanned.paving().equals(route.paving())
                                && replanned.markers().equals(route.markers())
                                && replanned.first().chunk().equals(route.first().chunk())
                                && replanned.second().chunk().equals(route.second().chunk()),
                        "Ancient routing depended on the first requested chunk");
                var probes = route.paving().entrySet().stream().sorted(Map.Entry.comparingByKey())
                        .filter(entry -> new ChunkPos(entry.getKey()).getChessboardDistance(route.first().chunk()) > 4
                                && new ChunkPos(entry.getKey()).getChessboardDistance(route.second().chunk()) > 4)
                        .limit(8).map(entry -> entry.getValue().getFirst().toShortString()).toList();
                MinecraftRedux.LOGGER.info("Ancient route seed={}: {} {} to {} {}, {} paving columns, probes {}",
                        seed, route.first().structure().getRegisteredName(), route.first().chunk(),
                        route.second().structure().getRegisteredName(), route.second().chunk(), count, probes);
            }
        }
        require(found > 0, "No ancient routes on the sampled mainland for seed " + seed);
        require(cairns > 0, "No cairns on the sampled ancient routes for seed " + seed);
    }

    private static SurfaceClimate surface(NoiseBasedChunkGenerator generator, RandomState state) {
        return ContinentalClimate.seed(state.sampler()).surface((MultiNoiseBiomeSource) generator.getBiomeSource());
    }

    private static double inlandRunLength(SurfaceClimate surface, ContinentalModel model) {
        var continent = model.continent(0, 0);
        int inlandSamples = 0, inlandRuns = 0;
        for (int direction = 0; direction < 2; direction++) {
            for (int line = -8; line <= 8; line++) {
                String previous = "";
                for (int offset = -320; offset <= 320; offset++) {
                    int x = (int) continent.centerX() + (direction == 0 ? offset * 32 : line * 256);
                    int z = (int) continent.centerZ() + (direction == 1 ? offset * 32 : line * 256);
                    var sample = model.sample(x, z);
                    if (sample.continentalness() < 0.08 || sample.riverDistance() < 60) {
                        previous = "";
                        continue;
                    }
                    var id = surface.surfaceBiome(x >> 2, z >> 2).getRegisteredName();
                    inlandSamples++;
                    if (!id.equals(previous)) inlandRuns++;
                    previous = id;
                }
            }
        }
        return inlandSamples * 32.0 / inlandRuns;
    }

    private static void surveyRegions(Path reports, SurfaceClimate surface, ContinentalModel model,
                                      long seed, double runLength) {
        var continent = model.continent(0, 0);
        var small = new TreeMap<String, Integer>();
        var contacts = new TreeMap<String, Integer>();
        int covered = 0;
        for (double latitude : new double[]{-0.65, -0.30, 0, 0.30, 0.65}) {
            for (double longitude : new double[]{-0.50, 0, 0.50}) {
                int x = ((int) (continent.centerX() + continent.radiusX() * longitude) >> 2) - 64;
                int z = ((int) (continent.centerZ() + continent.radiusZ() * latitude) >> 2) - 64;
                covered += surveyWindow(surface, model, x, z, small, contacts);
            }
        }
        String report = "Mean sampled inland run (blocks): " + runLength
                + "\nFine inland samples (4-block grid): " + covered
                + "\nIsolated inland components smaller than 400 square blocks (by biome): " + small
                + "\nSelected climate and transition contacts (4-block cell edges): " + contacts;
        try {
            Files.writeString(reports.resolve("regions-normal-" + seed + ".txt"), report + "\n");
        } catch (java.io.IOException exception) { throw new java.io.UncheckedIOException(exception); }
        MinecraftRedux.LOGGER.info("Continental regions seed={}: {}", seed, report);
    }

    private static int surveyWindow(SurfaceClimate surface, ContinentalModel model, int x0, int z0,
                                    Map<String, Integer> small, Map<String, Integer> contacts) {
        int width = 128;
        String[] biomes = new String[width * width];
        int covered = 0;
        for (int z = 0; z < width; z++) for (int x = 0; x < width; x++) {
            var sample = model.sample((x0 + x) * 4, (z0 + z) * 4);
            if (sample.continentalness() < 0.08 || sample.riverDistance() < 60) continue;
            int cell = z * width + x;
            String biome = surface.surfaceBiome(x0 + x, z0 + z).getRegisteredName();
            biomes[cell] = biome;
            if (x > 0) countContact(biome, biomes[cell - 1], contacts);
            if (z > 0) countContact(biome, biomes[cell - width], contacts);
            covered++;
        }
        int[] queue = new int[biomes.length];
        boolean[] seen = new boolean[biomes.length];
        int[] steps = {-1, 1, -width, width};
        for (int i = 0; i < biomes.length; i++) {
            if (seen[i] || biomes[i] == null) continue;
            queue[0] = i;
            seen[i] = true;
            int end = 1;
            boolean clipped = false;
            for (int start = 0; start < end; start++) {
                int cell = queue[start];
                if (cell % width == 0 || cell % width == width - 1 || cell < width || cell >= biomes.length - width) {
                    clipped = true;
                }
                for (int step : steps) {
                    int neighbor = cell + step;
                    if (neighbor < 0 || neighbor >= biomes.length || (Math.abs(step) == 1 && neighbor / width != cell / width)) continue;
                    if (biomes[neighbor] == null) clipped = true;
                    if (seen[neighbor] || !biomes[i].equals(biomes[neighbor])) continue;
                    seen[neighbor] = true;
                    queue[end++] = neighbor;
                }
            }
            if (!clipped && end < 25) small.merge(biomes[i], 1, Integer::sum);
        }
        return covered;
    }

    private static void countContact(String first, String second, Map<String, Integer> contacts) {
        if (second == null || first.equals(second)) return;
        String a = transitionFamily(first);
        String b = transitionFamily(second);
        if (a.isEmpty() || b.isEmpty() || a.equals(b)) return;
        contacts.merge(a.compareTo(b) < 0 ? a + "/" + b : b + "/" + a, 1, Integer::sum);
    }

    private static String transitionFamily(String biome) {
        return switch (biome) {
            case "minecraft:desert", "minecraft:badlands", "minecraft-redux:sandstone_valley" -> "dry";
            case "minecraft:snowy_plains", "minecraft-redux:mantled_forest", "minecraft-redux:snowy_old_growth_taiga" -> "snow";
            case "minecraft:plains", "minecraft:forest", "minecraft:birch_forest",
                 "minecraft:sparse_jungle", "minecraft-redux:temperate_highlands" -> "green";
            case "minecraft-redux:brushland" -> "brushland";
            case "minecraft:grove" -> "grove";
            default -> "";
        };
    }
    private static void verifyRiverWater(ContinentalModel model, NoiseBasedChunkGenerator generator, RandomState state) {
        var continent = model.continent(0, 0);
        int riverChannels = 0;
        for (int branch : new int[]{-1, 1}) for (double longitude : new double[]{-0.55, 0, 0.55}) {
            int x = (int) (continent.centerX() + continent.radiusX() * longitude);
            int center = (int) (continent.centerZ() + branch * continent.radiusZ() * 0.36), bestZ = center;
            double bestDistance = Double.MAX_VALUE;
            for (int z = center - 800; z < center + 800; z += 4) {
                var sample = model.sample(x, z);
                if (sample.riverDistance() < bestDistance) {
                    bestDistance = sample.riverDistance(); bestZ = z;
                }
            }
            require(bestDistance < 4, "Missing inland drainage corridor");
            var column = generator.getBaseColumn(x, bestZ, LevelHeightAccessor.create(-64, 384), state);
            require(column.getBlock(62).is(net.minecraft.world.level.block.Blocks.WATER) && column.getBlock(67).isAir(),
                    "River channel is dry or roofed at " + x + "," + bestZ);
            // A drainage corridor can pass through a modeled inland lake. The lake keeps its own biome.
            if (model.sample(x & ~3, bestZ & ~3).continentalness() < 0) continue;
            riverChannels++;
            var biome = generator.getBiomeSource().getNoiseBiome(x >> 2, 62 >> 2, bestZ >> 2, state.sampler());
            require(biome.is(BiomeTags.IS_RIVER), "Water channel lost its river biome at " + x + "," + bestZ);
            int bankZ = bestZ + 96;
            require(!surface(generator, state).surfaceBiome(x >> 2, bankZ >> 2).is(BiomeTags.IS_RIVER),
                    "River biome extends past the channel at " + x + "," + bankZ);
        }
        require(riverChannels >= 4, "Too few inland river channels outside lakes");
    }
    private static void verifyMountainHeights(ContinentalModel model, NoiseBasedChunkGenerator generator, RandomState state, long seed) {
        var continent = model.continent(0, 0);
        int mountains = 0, lowlands = 0, mountainHeight = 0, lowlandHeight = 0;
        for (double latitude : new double[]{-0.6, -0.1, 0.6}) {
            int z = (int) (continent.centerZ() + continent.radiusZ() * latitude);
            for (int x = (int) (continent.centerX() - continent.radiusX() * 0.8); x < continent.centerX() + continent.radiusX() * 0.8; x += 128) {
                var sample = model.sample(x, z);
                if (sample.continentalness() < 0.15 || sample.riverDistance() < 200) continue;
                int height = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, LevelHeightAccessor.create(-64, 384), state);
                if (sample.mountains() > 0.45) { mountains++; mountainHeight += height; }
                else if (sample.mountains() < 0.1) { lowlands++; lowlandHeight += height; }
            }
        }
        require(mountains >= 3 && lowlands >= 10, "Missing mountain/lowland transect samples");
        double high = (double) mountainHeight / mountains, low = (double) lowlandHeight / lowlands;
        require(high > low + 20, "Modeled mountain belt did not shape real terrain: " + high + " vs " + low);
        MinecraftRedux.LOGGER.info("Continental terrain seed={}: mountain mean Y={}, lowland mean Y={}", seed, high, low);
    }
    private static void require(boolean condition, String message) { if (!condition) throw new IllegalStateException(message); }
    private ContinentalValidation() {}
}
