package com.haugen.redux;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import com.haugen.redux.worldgen.BasementPoolElement;
import com.haugen.redux.worldgen.VillagePlacement;
import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import com.mojang.serialization.JsonOps;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.SharedConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.HashMap;
import java.util.Optional;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipFile;

public class PlainsVillageGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void villageContainersHaveWorkingLootTablesInBothVariants(GameTestHelper helper) throws Exception {
        var tables = new HashSet<ResourceLocation>();
        int containers = 0;
        for (String source : uploadedTemplates()) {
            var id = ResourceLocation.parse(source);
            String name = id.getPath().substring(id.getPath().lastIndexOf('/') + 1);
            String expected = switch (name) {
                case "big_temple" -> "minecraft:chests/village/village_temple";
                case "blacksmith" -> "minecraft:chests/village/village_weaponsmith";
                case "cartographer_1" -> "minecraft:chests/village/village_cartographer";
                case "fisher_cottage_1" -> "minecraft:chests/village/village_fisher";
                default -> name.contains("_farm_") ? "minecraft-redux:chests/village/farm"
                        : "minecraft:chests/village/village_plains_house";
            };
            for (boolean zombie : new boolean[]{false, true}) {
                String path = zombie ? id.getPath().replace("village/plains/", "village/plains/zombie/") : id.getPath();
                String resource = "/data/" + id.getNamespace() + "/structure/" + path + ".nbt";
                try (var input = PlainsVillageGameTests.class.getResourceAsStream(resource)) {
                    helper.assertTrue(input != null, "Village template must exist: " + resource);
                    var template = NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap());
                    var palette = template.getList("palette", Tag.TAG_COMPOUND);
                    for (var tag : template.getList("blocks", Tag.TAG_COMPOUND)) {
                        var block = (net.minecraft.nbt.CompoundTag) tag;
                        String type = palette.getCompound(block.getInt("state")).getString("Name");
                        if (!Set.of("minecraft:chest", "minecraft:trapped_chest", "minecraft:barrel").contains(type)) continue;
                        var nbt = block.getCompound("nbt");
                        helper.assertTrue(nbt.getString("LootTable").equals(expected),
                                "Container must have loot matching its building: " + resource + " at " + block.get("pos"));
                        helper.assertTrue(nbt.getList("Items", Tag.TAG_COMPOUND).isEmpty(), "Template must not contain fixed loot: " + resource);
                        helper.assertTrue(!nbt.contains("LootTableSeed") || nbt.getLong("LootTableSeed") == 0,
                                "Village containers must roll independently, rather than repeat an exported seed");
                        tables.add(ResourceLocation.parse(nbt.getString("LootTable")));
                        containers++;
                    }
                }
            }
        }
        helper.assertTrue(containers > 0, "The check must inspect actual village containers");
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(helper.getLevel())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        for (var id : tables) {
            var key = net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE, id);
            var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(key);
            helper.assertTrue(table != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "Missing village loot table: " + id);
            for (int roll = 0; roll < 8; roll++) helper.assertTrue(!table.getRandomItems(params).isEmpty(), "Village table must produce loot: " + id);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fortifiedVillageResourcesAreRemoved(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var structures = access.registryOrThrow(Registries.STRUCTURE);
        for (String name : List.of("fortified_village", "fortified_desert_village")) {
            helper.assertTrue(!structures.containsKey(MinecraftRedux.id(name)),
                    "Removed village must not be registered: " + name);
        }
        helper.assertTrue(!access.registryOrThrow(Registries.STRUCTURE_SET).containsKey(MinecraftRedux.id("rare_village")),
                "Removed village structure set must not be registered");
        for (var id : access.registryOrThrow(Registries.TEMPLATE_POOL).keySet()) {
            helper.assertTrue(!id.getNamespace().equals(MinecraftRedux.MOD_ID)
                            || (!id.getPath().startsWith("village/fortified/") && !id.getPath().startsWith("village/desert/")),
                    "Unused village pool remains registered: " + id);
        }
        for (String name : List.of("on_plains_village_maps", "on_desert_village_maps")) {
            var tag = net.minecraft.tags.TagKey.create(Registries.STRUCTURE, ResourceLocation.withDefaultNamespace(name));
            for (var holder : structures.getTagOrEmpty(tag)) {
                helper.assertTrue(!holder.is(MinecraftRedux.id("fortified_village"))
                                && !holder.is(MinecraftRedux.id("fortified_desert_village")),
                        "Village maps must not target removed structures");
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void realTerrainVillageSitesRejectRoughGround(GameTestHelper helper) {
        var level = helper.getLevel();
        var access = level.registryAccess();
        var settings = access.registryOrThrow(Registries.NOISE_SETTINGS)
                .getHolderOrThrow(net.minecraft.world.level.levelgen.NoiseGeneratorSettings.OVERWORLD);
        var biome = access.registryOrThrow(Registries.BIOME).getHolderOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS);
        var generator = new net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator(
                new net.minecraft.world.level.biome.FixedBiomeSource(biome), settings);
        var randomState = net.minecraft.world.level.levelgen.RandomState.create(settings.value(),
                access.registryOrThrow(Registries.NOISE).asLookup(), 8675309);
        var structures = access.registryOrThrow(Registries.STRUCTURE);
        int accepted = 0;
        int rejected = 0;
        int landSites = 0;
        // This seed has a broad ocean near spawn; cover inland terrain as well.
        for (int x = -8192; x <= 8192; x += 1024) for (int z = -8192; z <= 8192; z += 1024) {
            var context = new Structure.GenerationContext(access, generator, generator.getBiomeSource(), randomState,
                    level.getStructureManager(), 8675309, new ChunkPos(x >> 4, z >> 4), level, holder -> true);
            boolean flat = VillagePlacement.hasFlatTerrain(context);
            if (generator.getBaseHeight(x + 8, z + 8, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState)
                    >= generator.getSeaLevel()) landSites++;
            for (String id : List.of("minecraft:village_plains", "minecraft:village_desert")) {
                boolean generates = ((JigsawStructure) structures.get(ResourceLocation.parse(id))).findGenerationPoint(context).isPresent();
                helper.assertTrue(generates == flat,
                        "Suitable sites must still generate ordinary villages: " + id);
            }
            if (flat) accepted++;
            else rejected++;
        }
        helper.assertTrue(accepted > 0 && rejected > 0, "Natural terrain must retain flat sites and reject rough sites: " + accepted + "/" + rejected);
        helper.assertTrue(accepted >= landSites / 10, "The terrain filter must retain a useful share of dry sites: " + accepted + "/" + landSites);
        MinecraftRedux.LOGGER.info("Village sites on real terrain: {} accepted, {} rejected, {} dry centers", accepted, rejected, landSites);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void villageTerrainAllowsGentleHillsAndRejectsCliffsAndWater(GameTestHelper helper) {
        helper.assertTrue(VillagePlacement.hasFlatTerrain((x, z) -> 70, 63), "Level dry terrain must be allowed");
        helper.assertTrue(VillagePlacement.hasFlatTerrain((x, z) -> 75 + x / 16, 63), "Gentle hills must be allowed");
        helper.assertTrue(!VillagePlacement.hasFlatTerrain((x, z) -> 80 + x / 2, 63), "Steep slopes must be rejected");
        helper.assertTrue(!VillagePlacement.hasFlatTerrain((x, z) -> x == 32 ? 100 : 70, 63), "Cliffs around the village center must be rejected");
        helper.assertTrue(!VillagePlacement.hasFlatTerrain((x, z) -> z == -32 ? 58 : 70, 63), "Submerged terrain must be rejected");
        helper.assertTrue(VillagePlacement.hasFlatTerrain((x, z) -> Math.abs(x)>32 || Math.abs(z)>32 ? 58 : 70,63),
                "Water outside the preliminary town-center area must be left to the actual footprint check");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void largerVillagesGrowAndNeverRepeatTheBigTemple(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var pools = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        var centers = pools.get(ResourceLocation.withDefaultNamespace("village/plains/town_centers"));
        int oldCount = 0;
        int newCount = 0;
        int temples = 0;
        boolean normalTemple = false;
        boolean abandonedTemple = false;
        for (int seed = 0; seed < 128; seed++) {
            for (int size : new int[]{6, 8}) {
                var context = new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(),
                        level.getChunkSource().randomState(), level.getStructureManager(), seed, new ChunkPos(0, 0), level, biome -> true);
                var stub = JigsawPlacement.addPieces(context, Holder.direct(centers), Optional.empty(), size, BlockPos.ZERO, true,
                        Optional.of(Heightmap.Types.WORLD_SURFACE_WG), size == 6 ? 80 : 112, PoolAliasLookup.EMPTY,
                        JigsawStructure.DEFAULT_DIMENSION_PADDING, JigsawStructure.DEFAULT_LIQUID_SETTINGS).orElseThrow();
                var pieces = stub.getPiecesBuilder().build().pieces();
                int count = 0;
                for (var piece : pieces) {
                    if (!(piece instanceof PoolElementStructurePiece placed) || !VillagePlacement.isBigTemple(placed.getElement())) continue;
                    count++;
                    if (location(level, placed.getElement()).contains("/zombie/")) abandonedTemple = true;
                    else normalTemple = true;
                }
                helper.assertTrue(count <= 1, "A village must never contain multiple big temples: seed=" + seed + " depth=" + size);
                temples += count;
                if (size == 6) oldCount += pieces.size();
                else newCount += pieces.size();
            }
        }
        helper.assertTrue(newCount > oldCount * 1.2, "Larger settings must grow layouts by at least 20% on average: " + oldCount + " -> " + newCount);
        helper.assertTrue(temples > 0 && normalTemple && abandonedTemple, "The cap must allow temples in both village variants");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void largeHouseAppearsInPlainsVillageLayouts(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var village = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .get(ResourceLocation.withDefaultNamespace("village_plains"));
        int houses = 0;
        // Added uploads increase the pool's choices. Match the exhaustive upload check's
        // seed budget and stop as soon as this particular large house attaches.
        for (int seed = 0; seed < 512 && houses == 0; seed++) {
            var context = new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(),
                    level.getChunkSource().randomState(), level.getStructureManager(), seed, new ChunkPos(0,0), level, biome -> true);
            // Test pool connectivity independently of the test world's near-bedrock surface.
            var layout = ((JigsawStructure)village).findGenerationPoint(context).orElseThrow();
            int count = (int) layout.getPiecesBuilder().build().pieces().stream()
                    .filter(piece -> piece instanceof PoolElementStructurePiece poolPiece
                            && poolPiece.getElement().toString().contains("minecraft-redux:village/plains/houses/large_house_1"))
                    .count();
            houses += count;
        }
        helper.assertTrue(houses > 0, "The custom house must actually attach in generated plains village layouts");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void basementSurvivesPlacementAndPoolSerialization(GameTestHelper helper) throws Exception {
        var level = helper.getLevel();
        var templates = level.getStructureManager();
        var random = RandomSource.create(1);
        var pool = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL)
                .get(ResourceLocation.withDefaultNamespace("village/plains/houses"));
        var element = pool.getShuffledTemplates(random).stream()
                .filter(piece -> piece.toString().contains("minecraft-redux:village/plains/houses/large_house_1"))
                .findFirst().orElseThrow();
        // Structure pieces persist their pool elements in chunk NBT; the custom type must round-trip.
        var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var encoded = StructurePoolElement.CODEC.encodeStart(ops, element).getOrThrow();
        var restored = StructurePoolElement.CODEC.parse(ops, encoded).getOrThrow();
        helper.assertTrue(restored instanceof BasementPoolElement, "Saved village pieces must retain basement placement");
        int entranceY;
        try (var input = PlainsVillageGameTests.class.getResourceAsStream(
                "/data/minecraft-redux/structure/village/plains/houses/large_house_1.nbt")) {
            var source = NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap());
            entranceY = source.getList("blocks", Tag.TAG_COMPOUND).stream().map(tag -> (net.minecraft.nbt.CompoundTag) tag)
                    .filter(block -> block.getCompound("nbt").getString("name").equals("minecraft:building_entrance"))
                    .findFirst().orElseThrow().getList("pos", Tag.TAG_INT).getInt(1);
        }
        int depth = entranceY - 1;
        helper.assertTrue(encoded.getAsJsonObject().get("basement_depth").getAsInt() == depth,
                "Basement offset must follow the current NBT entrance, rather than an old export");

        for (var rotation : Rotation.values()) {
            var origin = new BlockPos(2048 + rotation.ordinal() * 32, 100, 2048);
            var floor = origin.below(depth).offset(new BlockPos(4, 0, 4).rotate(rotation));
            var cellar = origin.below(depth).offset(new BlockPos(4, 1, 4).rotate(rotation));
            var upstairs = origin.below(depth).offset(new BlockPos(4, 4, 4).rotate(rotation));
            level.setBlockAndUpdate(cellar, Blocks.STONE.defaultBlockState());
            var entrance = restored.getShuffledJigsawBlocks(templates, origin, rotation, random).stream()
                    .filter(jigsaw -> jigsaw.nbt().getString("name").equals("minecraft:building_entrance")).findFirst().orElseThrow();
            helper.assertTrue(entrance.pos().getY() == origin.getY() + 1,
                    "Village entrance must be one block above the reserved building bounds");
            helper.assertTrue(restored.place(templates, level, level.structureManager(), level.getChunkSource().getGenerator(),
                    origin, origin, rotation, BoundingBox.infinite(), random, LiquidSettings.IGNORE_WATERLOGGING, false),
                    "House must place for " + rotation);
            helper.assertTrue(floor.getY() < restored.getBoundingBox(templates, origin, rotation).minY(),
                    "Basement must sit below the reserved village building bounds");
            helper.assertTrue(level.getBlockState(floor).is(Blocks.STONE), "Original basement floor must be placed");
            for (int support=1;support<=4;support++) helper.assertTrue(level.getBlockState(floor.below(support)).is(Blocks.STONE),
                    "Foundations must extend below the basement floor without filling its interior");
            helper.assertTrue(level.getBlockState(cellar).isAir(), "Basement air must clear the existing terrain");
            helper.assertTrue(level.getBlockState(upstairs).is(Blocks.OAK_PLANKS), "Original upper floor must be placed");
            helper.assertTrue(level.getBlockState(entrance.pos()).isAir(), "Entrance socket must be replaced with its authored final state");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void allUploadedTemplatesAppearInVillageLayouts(GameTestHelper helper) throws Exception {
        var level = helper.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var village = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .get(ResourceLocation.withDefaultNamespace("village_plains"));
        var expected = uploadedTemplates();
        var remaining = new HashSet<>(expected);
        var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        for (int seed = 0; seed < 512 && !remaining.isEmpty(); seed++) {
            var context = new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(),
                    level.getChunkSource().randomState(), level.getStructureManager(), seed, new ChunkPos(0, 0), level, biome -> true);
            // This is a pool-coverage test; terrain acceptance is checked separately on safe-height fixtures.
            var stub = ((JigsawStructure) village).findGenerationPoint(context).orElseThrow();
            for (var piece : stub.getPiecesBuilder().build().pieces()) {
                if (!(piece instanceof PoolElementStructurePiece poolPiece)) continue;
                var encoded = StructurePoolElement.CODEC.encodeStart(ops, poolPiece.getElement()).getOrThrow().getAsJsonObject();
                if (encoded.has("location")) {
                    String id = normalize(encoded.get("location").getAsString());
                    helper.assertTrue(!id.startsWith("minecraft:village/plains/houses/"),
                            "A vanilla building still generated: " + id);
                    helper.assertTrue(!ReduxWorldgenRemovalPolicy.INSTANCE.structureTemplateReplacements().containsKey(ResourceLocation.parse(id)),
                            "A replaced vanilla structure still generated: " + id);
                    remaining.remove(id);
                }
            }
        }
        helper.assertTrue(remaining.isEmpty(), "Uploaded structures that never attached in 512 village layouts: " + remaining);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void customHousePoolsRemoveVanillaBuildingsAndRetainReplacementWeights(GameTestHelper helper) throws Exception {
        var level = helper.getLevel();
        var registry = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        var ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var replacements = ReduxWorldgenRemovalPolicy.INSTANCE.structureTemplateReplacements();
        var applied = new HashSet<ResourceLocation>();
        // Read pristine vanilla resources, not our classloader overrides, and compare every replacement.
        try (var vanilla = new ZipFile(Path.of(SharedConstants.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toFile())) {
            for (String name : List.of("houses", "zombie/houses", "town_centers")) {
                String poolName = "village/plains/" + name;
                var pool = registry.get(ResourceLocation.withDefaultNamespace(poolName));
                var actual = StructureTemplatePool.DIRECT_CODEC.encodeStart(ops, pool).getOrThrow().getAsJsonObject();
                var loaded = new HashMap<String, JsonObject>();
                for (var tag : actual.getAsJsonArray("elements")) {
                    var entry = tag.getAsJsonObject();
                    var element = entry.getAsJsonObject("element");
                    if (!element.has("location")) continue;
                    String location = element.get("location").getAsString();
                    if (name.endsWith("houses")) helper.assertTrue(location.startsWith("minecraft-redux:"),
                            "House pools must contain only custom buildings: " + location);
                    helper.assertTrue(loaded.put(location, entry) == null, "Duplicate template in " + poolName + ": " + location);
                }
                var resource = vanilla.getEntry("data/minecraft/worldgen/template_pool/" + poolName + ".json");
                try (var reader = new InputStreamReader(vanilla.getInputStream(resource), StandardCharsets.UTF_8)) {
                    var original = JsonParser.parseReader(reader).getAsJsonObject();
                    for (var tag : original.getAsJsonArray("elements")) {
                        var entry = tag.getAsJsonObject();
                        var element = entry.getAsJsonObject("element");
                        if (!element.has("location")) continue;
                        String source = element.get("location").getAsString();
                        var key = ResourceLocation.parse(normalize(source));
                        var replacement = replacements.get(key);
                        if (name.endsWith("houses") && replacement == null) {
                            helper.assertTrue(!loaded.containsKey(source), "Unreplaced vanilla building must leave the pool: " + source);
                            continue;
                        }
                        String target = replacement == null ? source : replacement.toString();
                        if (replacement != null) {
                            applied.add(key);
                            if (name.startsWith("zombie/") || source.contains("/zombie/")) target = target.replace("village/plains/", "village/plains/zombie/");
                            helper.assertTrue(!loaded.containsKey(source), "Replaced vanilla piece must leave the pool: " + source);
                        }
                        var actualEntry = loaded.get(target);
                        helper.assertTrue(actualEntry != null, "Missing template in " + poolName + ": " + target);
                        helper.assertTrue(actualEntry.get("weight").equals(entry.get("weight")), "Changed weight for " + target);
                        var actualElement = actualEntry.getAsJsonObject("element");
                        helper.assertTrue(actualElement.get("processors").equals(element.get("processors")), "Changed processors for " + target);
                        helper.assertTrue(actualElement.get("projection").equals(element.get("projection")), "Changed projection for " + target);
                    }
                }
            }
        }
        helper.assertTrue(applied.equals(replacements.keySet()), "Every configured replacement must match a real vanilla entry");

        var referenced = new HashSet<String>();
        for (var id : List.of(ResourceLocation.withDefaultNamespace("village/plains/houses"),
                ResourceLocation.withDefaultNamespace("village/plains/town_centers"), MinecraftRedux.id("village/plains/temples"),
                MinecraftRedux.id("village/plains/conjoined_houses"))) {
            for (var piece : new HashSet<>(registry.get(id).getShuffledTemplates(RandomSource.create(0)))) {
                String location = location(level, piece);
                if (location.startsWith("minecraft-redux:") && !location.contains("/zombie/")) referenced.add(location);
            }
        }
        helper.assertTrue(referenced.equals(uploadedTemplates()), "Every uploaded NBT must be registered, with no stale template paths: " + referenced);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void replacedTownCentersGrowNormalAndAbandonedVillages(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var pools = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        var centers = pools.get(ResourceLocation.withDefaultNamespace("village/plains/town_centers"));
        for (var center : new HashSet<>(centers.getShuffledTemplates(RandomSource.create(0)))) {
            String centerId = location(level, center);
            boolean zombie = centerId.contains("/zombie/");
            helper.assertTrue(centerId.startsWith("minecraft-redux:"), "All town centers must use the uploaded replacements");
            var forced = Holder.direct(new StructureTemplatePool(centers.getFallback(), List.of(Pair.of(center, 1))));
            var context = new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(),
                    level.getChunkSource().randomState(), level.getStructureManager(), 1, new ChunkPos(0, 0), level, biome -> true);
            var stub = JigsawPlacement.addPieces(context, forced, Optional.empty(), 6, BlockPos.ZERO, true,
                    Optional.of(Heightmap.Types.WORLD_SURFACE_WG), 80, PoolAliasLookup.EMPTY,
                    JigsawStructure.DEFAULT_DIMENSION_PADDING, JigsawStructure.DEFAULT_LIQUID_SETTINGS).orElseThrow();
            var pieces = stub.getPiecesBuilder().build().pieces();
            helper.assertTrue(pieces.size() > 1, "Town center must grow a village: " + centerId);
            boolean hasRoad = false;
            for (var piece : pieces) {
                if (!(piece instanceof PoolElementStructurePiece poolPiece)) continue;
                String id = location(level, poolPiece.getElement());
                helper.assertTrue(!normalize(id).startsWith("minecraft:village/plains/houses/"),
                        "A vanilla building still generated: " + id);
                if (id.contains("/streets/")) hasRoad = true;
                // Some unchanged vanilla zombie entries intentionally reuse normal templates.
                if (id.contains("/streets/") || id.startsWith("minecraft-redux:village/plains/")) helper.assertTrue(id.contains("/zombie/") == zombie,
                        "Town center must grow the matching village variant: " + centerId + " -> " + id);
                helper.assertTrue(!ReduxWorldgenRemovalPolicy.INSTANCE.structureTemplateReplacements().containsKey(ResourceLocation.parse(normalize(id))),
                        "Replaced vanilla template must not return through connected pools: " + id);
            }
            helper.assertTrue(hasRoad, "Town center street connectors must attach roads: " + centerId);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void abandonedTemplatesUseAbandonedChildPools(GameTestHelper helper) {
        var level = helper.getLevel();
        var pools = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        var pieces = new HashSet<>(pools.get(ResourceLocation.withDefaultNamespace("village/plains/zombie/houses"))
                .getShuffledTemplates(RandomSource.create(0)));
        pieces.addAll(pools.get(ResourceLocation.withDefaultNamespace("village/plains/town_centers")).getShuffledTemplates(RandomSource.create(0)));
        for (var piece : pieces) {
            if (!location(level, piece).startsWith("minecraft-redux:village/plains/zombie/")) continue;
            for (var socket : piece.getShuffledJigsawBlocks(level.getStructureManager(), BlockPos.ZERO, Rotation.NONE, RandomSource.create(0))) {
                String pool = socket.nbt().getString("pool");
                if (pool.startsWith("minecraft:village/plains/") && !pool.contains("/zombie/")) {
                    String abandoned = pool.replace("village/plains/", "village/plains/zombie/");
                    helper.assertTrue(!pools.containsKey(ResourceLocation.parse(abandoned)),
                            "Abandoned template points into a normal village pool despite an abandoned counterpart: " + pool);
                }
            }
        }
        helper.succeed();
    }

    private static String location(ServerLevel level, StructurePoolElement element) {
        var encoded = StructurePoolElement.CODEC.encodeStart(level.registryAccess().createSerializationContext(JsonOps.INSTANCE), element)
                .getOrThrow().getAsJsonObject();
        return encoded.has("location") ? encoded.get("location").getAsString() : "minecraft:empty";
    }

    private static String normalize(String location) {
        return location.replace("/zombie/", "/");
    }

    private static Set<String> uploadedTemplates() throws Exception {
        var templates = new HashSet<String>();
        var mod = FabricLoader.getInstance().getModContainer(MinecraftRedux.MOD_ID).orElseThrow();
        for (String folder : List.of("houses", "town_centers")) {
            var directory = mod.findPath("data/minecraft-redux/structure/village/plains/" + folder).orElseThrow();
            try (var files = Files.list(directory)) {
                files.filter(path -> path.toString().endsWith(".nbt")).forEach(path -> templates.add(
                        "minecraft-redux:village/plains/" + folder + "/" + path.getFileName().toString().replaceFirst("\\.nbt$", "")));
            }
        }
        return templates;
    }
}
