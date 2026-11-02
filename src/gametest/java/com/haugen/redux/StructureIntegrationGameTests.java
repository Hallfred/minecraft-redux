package com.haugen.redux;

import com.mojang.serialization.JsonOps;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.NbtOps;

import java.util.List;
import java.util.Set;

public class StructureIntegrationGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void savedEndChorusPiecesReloadWithSafePlacement(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(1, 12, 1));
        var bounds = net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(origin.offset(-8, -1, -8), origin.offset(8, 16, 8));
        var legacy = StructurePoolElement.CODEC.parse(level.registryAccess().createSerializationContext(JsonOps.INSTANCE),
                JsonParser.parseString("""
                        {"element_type":"minecraft:feature_pool_element","feature":"minecraft:chorus_plant","projection":"rigid"}
                        """)).getOrThrow();
        var piece = new net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece(level.getStructureManager(), legacy,
                origin, 0, net.minecraft.world.level.block.Rotation.NONE, bounds,
                net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings.APPLY_WATERLOGGING);
        var context = net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(level);
        var saved = piece.createTag(context);
        helper.assertTrue(saved.getCompound("pool_element").getString("feature").equals("minecraft:chorus_plant"),
                "Fixture must contain the old feature reference stored in existing castle chunks");
        var loaded = new net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece(context, saved);
        helper.assertTrue(loaded.createTag(context).getCompound("pool_element").getString("feature").equals("minecraft-redux:structure/chorus_plant"),
                "Reloaded structure pieces must persist the repaired feature ID");
        helper.assertTrue(saved.getCompound("pool_element").getString("feature").equals("minecraft:chorus_plant"),
                "Loading must not mutate the supplied chunk data");
        level.setBlock(origin.below(), net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState(), 3);
        loaded.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(0),
                bounds, new ChunkPos(origin), origin);
        helper.assertTrue(level.getBlockState(origin).is(net.minecraft.world.level.block.Blocks.CHORUS_PLANT)
                || level.getBlockState(origin).is(net.minecraft.world.level.block.Blocks.CHORUS_FLOWER),
                "A saved castle piece must place chorus successfully after reloading");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void endStructureChorusDecorationsCanBePlaced(GameTestHelper helper) {
        var level = helper.getLevel();
        var pools = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        var origin = helper.absolutePos(new BlockPos(1, 2, 1));
        for (var name : List.of("end_castle/chorus_plant", "end_lighthouse/chorus_plant")) {
            var pool = pools.get(ResourceLocation.fromNamespaceAndPath(MinecraftRedux.MOD_ID, name));
            var element = pool.getShuffledTemplates(RandomSource.create(0)).stream()
                    .filter(piece -> piece instanceof net.minecraft.world.level.levelgen.structure.pools.FeaturePoolElement)
                    .findFirst().orElseThrow();
            boolean grew = false;
            for (int seed = 0; seed < 16; seed++) {
                level.setBlock(origin.below(), net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState(), 3);
                level.setBlock(origin, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                element.place(level.getStructureManager(), level, level.structureManager(), level.getChunkSource().getGenerator(),
                        origin, origin, net.minecraft.world.level.block.Rotation.NONE,
                        net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(origin.offset(-8, -1, -8), origin.offset(8, 16, 8)),
                        RandomSource.create(seed), net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings.APPLY_WATERLOGGING, false);
                grew |= level.getBlockState(origin).is(net.minecraft.world.level.block.Blocks.CHORUS_PLANT)
                        || level.getBlockState(origin).is(net.minecraft.world.level.block.Blocks.CHORUS_FLOWER);
            }
            helper.assertTrue(grew, "Structure chorus decoration must grow at its jigsaw position: " + name);
        }
        helper.succeed();
    }

    private static final List<String> STRUCTURES = List.of("piglin_donjon", "piglin_camp", "illager_camp",
            "end_castle", "end_lighthouse", "end_ship", "illager_manor", "remnant_bee_keeper",
            "remnant_bunny_base", "remnant_classic_village", "remnant_taiga_castle");

    private static boolean imported(ResourceLocation id) {
        String path = id.getPath();
        if (id.getNamespace().equals("minecraft")) return path.startsWith("illager_mansion/") || path.startsWith("nether_fortress/") || path.equals("end_city/ship");
        return id.getNamespace().equals(MinecraftRedux.MOD_ID) && (path.startsWith("donjon/")
                || path.startsWith("end_castle/") || path.startsWith("end_lighthouse/") || path.startsWith("end_ships/")
                || path.startsWith("piglin_camp/") || path.startsWith("illager_camp") || path.startsWith("remnant/"));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void importedTemplatesAndPoolsHaveAllDependencies(GameTestHelper helper) throws Exception {
        var level = helper.getLevel();
        var resources = level.getServer().getResourceManager();
        int templates = 0;
        for (var entry : resources.listResources("structure", id -> id.getPath().endsWith(".nbt")).entrySet()) {
            var resource = entry.getKey();
            var id = ResourceLocation.fromNamespaceAndPath(resource.getNamespace(), resource.getPath().substring(10, resource.getPath().length() - 4));
            if (!imported(id)) continue;
            try (var input = entry.getValue().open()) {
                var nbt = NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap());
                verifyNbt(helper, nbt, id.toString());
                helper.assertTrue(level.getStructureManager().get(id).isPresent(), "Template must load: " + id);
            }
            templates++;
        }
        var pools = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        int checkedPools = 0;
        for (var id : pools.keySet()) {
            if (!imported(id)) continue;
            var pool = pools.get(id);
            for (var element : new java.util.HashSet<>(pool.getShuffledTemplates(RandomSource.create(1)))) {
                verifyElement(helper, StructurePoolElement.CODEC.encodeStart(level.registryAccess().createSerializationContext(JsonOps.INSTANCE), element)
                        .getOrThrow(), id.toString());
            }
            checkedPools++;
        }
        helper.assertTrue(templates > 700 && checkedPools > 70, "Validation must cover the full imported template and pool collection");
        MinecraftRedux.LOGGER.info("Validated {} imported structure templates and {} pools", templates, checkedPools);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vaultKeysMatchTheirExportedItemComponents(GameTestHelper helper) throws Exception {
        var level = helper.getLevel();
        int checked = 0;
        var checkedKeys = new java.util.HashSet<String>();
        // Inspect every vault, including all castle and ship variants, to catch component mismatches.
        for (var entry : level.getServer().getResourceManager().listResources("structure", id -> id.getPath().endsWith(".nbt")).entrySet()) {
            var resource = entry.getKey();
            var id = ResourceLocation.fromNamespaceAndPath(resource.getNamespace(), resource.getPath().substring(10, resource.getPath().length() - 4));
            if (!imported(id)) continue;
            try (var input = entry.getValue().open()) {
                var nbt = NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap());
                for (var block : nbt.getList("blocks", Tag.TAG_COMPOUND)) {
                    var data = ((CompoundTag) block).getCompound("nbt");
                    if (!data.getString("id").equals("minecraft:vault")) continue;
                    var expected = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE),
                            data.getCompound("config").getCompound("key_item")).getOrThrow();
                    var name = expected.getHoverName().getString();
                    String key = switch (name) {
                        case "End Castle Key" -> "end_castle_key";
                        case "End Ship Key" -> "end_ship_key";
                        case "Piglin Donjon Key" -> "piglin_donjon_key";
                        case "Nether Keep Key" -> "nether_keep_key";
                        default -> throw new IllegalStateException("Unexpected vault key " + name + " in " + id);
                    };
                    var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                            ResourceLocation.parse("minecraft-redux:keys/" + key)));
                    var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.EMPTY);
                    var loot = table.getRandomItems(params);
                    helper.assertTrue(loot.size() == 1 && ItemStack.isSameItemSameComponents(expected, loot.getFirst()),
                            "Dropped " + key + " must match all vault key components in " + id);
                    checkedKeys.add(key);
                    checked++;
                }
            }
        }
        helper.assertTrue(checked >= 4 && checkedKeys.containsAll(List.of("end_castle_key", "end_ship_key", "piglin_donjon_key", "nether_keep_key")),
                "Check every imported vault key family");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void importedLootReferencesResolve(GameTestHelper helper) throws Exception {
        var resources = helper.getLevel().getServer().getResourceManager();
        int checked = 0;
        for (var entry : resources.listResources("loot_table", id -> id.getPath().endsWith(".json")
                && (id.getNamespace().equals(MinecraftRedux.MOD_ID)
                || id.getNamespace().equals("minecraft") && id.getPath().startsWith("loot_table/chests/illager_mansion/"))).entrySet()) {
            try (var reader = entry.getValue().openAsReader()) {
                verifyLootReferences(helper, JsonParser.parseReader(reader), entry.getKey().toString());
            }
            checked++;
        }
        helper.assertTrue(checked > 100, "Check the authored and generated loot tables");
        helper.succeed();
    }

    private static void verifyLootReferences(GameTestHelper helper, com.google.gson.JsonElement json, String source) {
        if (json.isJsonArray()) { json.getAsJsonArray().forEach(child -> verifyLootReferences(helper, child, source)); return; }
        if (!json.isJsonObject()) return;
        var object = json.getAsJsonObject();
        if (object.has("function") && object.get("function").getAsString().equals("minecraft:exploration_map")) {
            var id = ResourceLocation.parse(object.get("destination").getAsString());
            var tag = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE)
                    .getTag(net.minecraft.tags.TagKey.create(Registries.STRUCTURE, id));
            helper.assertTrue(tag.isPresent() && tag.get().stream().anyMatch(structure -> structure.value().biomes().size() > 0),
                    "Exploration map must locate an enabled structure: " + id);
        }
        if (object.has("type") && object.get("type").getAsString().equals("minecraft:loot_table")
                && object.has("value") && object.get("value").isJsonPrimitive()) {
            var id = ResourceLocation.parse(object.get("value").getAsString());
            var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
            helper.assertTrue(table != LootTable.EMPTY, "Missing nested loot table " + id + " from " + source);
        }
        object.entrySet().forEach(entry -> verifyLootReferences(helper, entry.getValue(), source));
    }

    private static void verifyElement(GameTestHelper helper, com.google.gson.JsonElement json, String source) {
        if (json.isJsonArray()) { json.getAsJsonArray().forEach(child -> verifyElement(helper, child, source)); return; }
        if (!json.isJsonObject()) return;
        var object = json.getAsJsonObject();
        if (object.has("location")) {
            var id = ResourceLocation.parse(object.get("location").getAsString());
            helper.assertTrue(helper.getLevel().getStructureManager().get(id).isPresent(), "Missing template " + id + " in " + source);
        }
        if (object.has("element_type") && object.get("element_type").getAsString().equals("minecraft:feature_pool_element")) {
            var feature = net.minecraft.world.level.levelgen.placement.PlacedFeature.CODEC
                    .parse(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE), object.get("feature")).getOrThrow();
            helper.assertTrue(feature.value().placement().stream().noneMatch(modifier -> modifier instanceof net.minecraft.world.level.levelgen.placement.BiomeFilter),
                    "Jigsaw features must not require biome-decoration placement context: " + source);
        }
        object.entrySet().forEach(entry -> verifyElement(helper, entry.getValue(), source));
    }

    private static void verifyNbt(GameTestHelper helper, Tag tag, String source) {
        if (tag instanceof CompoundTag compound) {
            for (var key : compound.getAllKeys()) {
                var child = compound.get(key);
                if (child.getId() == Tag.TAG_STRING) {
                    var value = compound.getString(key);
                    helper.assertTrue(!value.contains("nova_structures:"), "Old namespace in " + source + ": " + value);
                    if (key.equals("pool")) helper.assertTrue(helper.getLevel().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL)
                            .containsKey(ResourceLocation.parse(value)), "Missing jigsaw pool " + value + " in " + source);
                    if (key.equals("LootTable") || key.equals("loot_table") || key.equals("DeathLootTable")
                            || key.equals("items_to_drop_when_ominous") || (key.equals("data") && value.startsWith("minecraft-redux:"))) {
                        var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(value)));
                        helper.assertTrue(table != LootTable.EMPTY, "Missing loot table " + value + " in " + source);
                    }
                }
                verifyNbt(helper, child, source);
            }
        } else if (tag instanceof ListTag list) list.forEach(child -> verifyNbt(helper, child, source));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void everyImportedStructureBuildsConnectedPieces(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var registry = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (var name : java.util.stream.Stream.concat(STRUCTURES.stream().map(n -> "minecraft-redux:" + n), java.util.stream.Stream.of("minecraft:fortress")).toList()) {
            var id = ResourceLocation.parse(name);
            var structure = registry.get(id);
            helper.assertTrue(structure != null && structure.biomes().size() > 0, "Structure must have eligible biomes: " + id);
            var dimension = name.contains("end_") ? Level.END : name.contains("piglin") || name.equals("minecraft:fortress") ? Level.NETHER : Level.OVERWORLD;
            ServerLevel level = server.getLevel(dimension);
            boolean connected = false;
            int largest = 0;
            for (int seed = 0; seed < 4; seed++) {
                var generator = level.getChunkSource().getGenerator();
                var context = new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(),
                        level.getChunkSource().randomState(), level.getStructureManager(), seed, new ChunkPos(100, 100), level, biome -> true);
                var stub = structure.findValidGenerationPoint(context);
                if (stub.isEmpty()) continue;
                int pieces = stub.get().getPiecesBuilder().build().pieces().size();
                largest = Math.max(largest, pieces);
                connected |= pieces > 1;
            }
            helper.assertTrue(connected || Set.of("remnant_bunny_base", "remnant_bee_keeper", "remnant_taiga_castle").contains(id.getPath()),
                    "Jigsaws must assemble connected pieces: " + id + " (largest layout: " + largest + ")");
            helper.assertTrue(largest > 0, "Structure must produce pieces: " + id);
            MinecraftRedux.LOGGER.info("Assembled {}: largest of four layouts = {} pieces", id, largest);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void biomePlacementAndRarityMatchTheProject(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var biomes = access.registryOrThrow(Registries.BIOME);
        var structures = access.registryOrThrow(Registries.STRUCTURE);
        for (var name : List.of("illager_camp", "illager_manor", "remnant_bee_keeper", "remnant_classic_village", "remnant_taiga_castle")) {
            var structure = structures.get(ResourceLocation.parse("minecraft-redux:" + name));
            helper.assertTrue(structure.biomes().stream().anyMatch(b -> b.unwrapKey().orElseThrow().location().getNamespace().equals(MinecraftRedux.MOD_ID)),
                    name + " must reach Redux's authored biomes");
        }
        var camp = structures.get(ResourceLocation.parse("minecraft-redux:illager_camp"));
        for (var name : List.of("cave/deep_caves", "cave/frostfire_caves")) helper.assertTrue(!camp.biomes().contains(
                biomes.getHolderOrThrow(ResourceKey.create(Registries.BIOME, ResourceLocation.parse("minecraft-redux:" + name)))), "Surface camps must exclude caves");
        var set = access.registryOrThrow(Registries.STRUCTURE_SET).get(ResourceLocation.parse("minecraft-redux:remnants"));
        var placement = (net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement) set.placement();
        var encoded = net.minecraft.world.level.levelgen.structure.placement.StructurePlacement.CODEC
                .encodeStart(access.createSerializationContext(JsonOps.INSTANCE), placement).getOrThrow().getAsJsonObject();
        helper.assertTrue(placement.spacing() >= 120 && encoded.get("frequency").getAsFloat() <= 0.25F && set.structures().size() == 4,
                "Remnants must be super rare and reference only available structures");
        helper.assertTrue(!structures.containsKey(MinecraftRedux.id("remnant_bridge_remnant")), "Bridge Remnant must be removed from the structure registry");
        var resources = helper.getLevel().getServer().getResourceManager();
        for (String path : List.of("structure/remnant/bridge_remnant.nbt", "worldgen/template_pool/remnant/bridge_remnant.json",
                "worldgen/structure/remnant_bridge_remnant.json")) {
            helper.assertTrue(resources.getResource(MinecraftRedux.id(path)).isEmpty(), "Removed Bridge Remnant asset must not be packaged: " + path);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void revampedEndCityShipStillAwardsElytra(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(0, 90, 0));
        var ship = new net.minecraft.world.level.levelgen.structure.structures.EndCityPieces.EndCityPiece(
                level.getStructureManager(), "ship", origin, net.minecraft.world.level.block.Rotation.NONE, true);
        helper.assertTrue(ship.template().getSize().equals(new BlockPos(13, 26, 29)), "End Cities must use the uploaded brigantine with corrected orientation");
        ship.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(1),
                ship.getBoundingBox(), new ChunkPos(origin), origin);
        var frames = level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ItemFrame.class,
                net.minecraft.world.phys.AABB.of(ship.getBoundingBox()));
        helper.assertTrue(frames.stream().anyMatch(frame -> frame.getItem().is(net.minecraft.world.item.Items.ELYTRA)
                && frame.survives()), "End Ship must spawn a mounted Elytra frame that survives");
        helper.assertTrue(!level.getEntitiesOfClass(net.minecraft.world.entity.monster.Shulker.class,
                net.minecraft.world.phys.AABB.of(ship.getBoundingBox())).isEmpty(), "End Ship must retain its shulker guards");
        helper.succeed();
    }
}
