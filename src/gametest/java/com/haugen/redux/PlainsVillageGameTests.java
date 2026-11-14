package com.haugen.redux;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import com.haugen.redux.worldgen.VillagePlacement;
import com.haugen.redux.content.removal.ReduxWorldgenRemovalPolicy;
import com.mojang.serialization.JsonOps;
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
import java.util.Optional;

public class PlainsVillageGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void villageContainersRollUsableLootInsteadOfExportedItemsOrSeeds(GameTestHelper helper) throws Exception {
        var level = helper.getLevel();
        var tables = new HashSet<ResourceLocation>();
        int containers = 0;
        var resources = level.getServer().getResourceManager().listResources("structure/village/plains", id ->
                id.getNamespace().equals(MinecraftRedux.MOD_ID) && id.getPath().endsWith(".nbt"));
        for (var resource : resources.entrySet()) try (var input = resource.getValue().open()) {
            var template = NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap());
            var palette = template.getList("palette", Tag.TAG_COMPOUND);
            for (var tag : template.getList("blocks", Tag.TAG_COMPOUND)) {
                var block = (net.minecraft.nbt.CompoundTag) tag;
                String type = palette.getCompound(block.getInt("state")).getString("Name");
                if (!Set.of("minecraft:chest", "minecraft:trapped_chest", "minecraft:barrel").contains(type)) continue;
                var nbt = block.getCompound("nbt");
                helper.assertTrue(!nbt.getString("LootTable").isBlank(), "Village container has no loot: " + resource.getKey());
                helper.assertTrue(nbt.getList("Items", Tag.TAG_COMPOUND).isEmpty(), "Template contains fixed exported loot");
                helper.assertTrue(!nbt.contains("LootTableSeed") || nbt.getLong("LootTableSeed") == 0,
                        "Village containers must roll independently instead of repeating an exported seed");
                tables.add(ResourceLocation.parse(nbt.getString("LootTable")));
                containers++;
            }
        }
        helper.assertTrue(containers > 0, "Fixture must inspect actual village containers");
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        for (var id : tables) {
            var table = level.getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE, id));
            helper.assertTrue(table != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "Missing village loot table: " + id);
            boolean producedLoot = false;
            for (int seed = 0; seed < 32; seed++) producedLoot |= !table.getRandomItems(params, seed).isEmpty();
            helper.assertTrue(producedLoot, "Village container cannot produce loot from " + id);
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
        helper.assertTrue(newCount > oldCount, "Larger settings must allow larger layouts: " + oldCount + " -> " + newCount);
        helper.assertTrue(temples > 0 && normalTemple && abandonedTemple, "The cap must allow temples in both village variants");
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
        int entranceY;
        try (var input = PlainsVillageGameTests.class.getResourceAsStream(
                "/data/minecraft-redux/structure/village/plains/houses/large_house_1.nbt")) {
            var source = NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap());
            entranceY = source.getList("blocks", Tag.TAG_COMPOUND).stream().map(tag -> (net.minecraft.nbt.CompoundTag) tag)
                    .filter(block -> block.getCompound("nbt").getString("name").equals("minecraft:building_entrance"))
                    .findFirst().orElseThrow().getList("pos", Tag.TAG_INT).getInt(1);
        }
        int depth = entranceY - 1;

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

    private static String location(ServerLevel level, StructurePoolElement element) {
        var encoded = StructurePoolElement.CODEC.encodeStart(level.registryAccess().createSerializationContext(JsonOps.INSTANCE), element)
                .getOrThrow().getAsJsonObject();
        return encoded.has("location") ? encoded.get("location").getAsString() : "minecraft:empty";
    }

    private static String normalize(String location) {
        return location.replace("/zombie/", "/");
    }

}
