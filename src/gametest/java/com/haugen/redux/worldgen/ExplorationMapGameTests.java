package com.haugen.redux.worldgen;

import com.haugen.redux.MinecraftRedux;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.List;

public class ExplorationMapGameTests implements FabricGameTest {
    private record Fixture(Holder<Structure> holder, ChunkPos chunk, BlockPos origin, BlockPos target, StructureStart start) {}

    private static Fixture village(GameTestHelper helper, int coordinate, int references) {
        var level = helper.getLevel();
        var holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(
                ResourceKey.create(Registries.STRUCTURE, ResourceLocation.withDefaultNamespace("village_plains")));
        var state = level.getChunkSource().getGeneratorState();
        var placement = (RandomSpreadStructurePlacement) state.getPlacementsForStructure(holder).getFirst();
        var origin = new BlockPos(coordinate, 70, coordinate);
        var chunk = placement.getPotentialStructureChunk(state.getLevelSeed(), coordinate >> 4, coordinate >> 4);
        var corner = new BlockPos(chunk.getMinBlockX(), 70, chunk.getMinBlockZ());
        var element = StructurePoolElement.single("minecraft-redux:village/plains/town_centers/well").apply(StructureTemplatePool.Projection.RIGID);
        var piece = new PoolElementStructurePiece(level.getStructureManager(), element, corner, 0, Rotation.NONE,
                element.getBoundingBox(level.getStructureManager(), corner, Rotation.NONE), LiquidSettings.APPLY_WATERLOGGING);
        var start = new StructureStart(holder.value(), chunk, references, new PiecesContainer(List.of(piece)));
        level.getChunk(chunk.x, chunk.z, ChunkStatus.STRUCTURE_STARTS).setStartForStructure(holder.value(), start);
        return new Fixture(holder, chunk, origin, placement.getLocatePos(chunk), start);
    }

    private static void clean(GameTestHelper helper, Fixture fixture) {
        helper.getLevel().getChunk(fixture.chunk.x, fixture.chunk.z, ChunkStatus.STRUCTURE_STARTS)
                .setStartForStructure(fixture.holder.value(), StructureStart.INVALID_START);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "explorer_maps", timeoutTicks = 600)
    public void mapFindsSavedTargetAndUpdatesLootCopies(GameTestHelper helper) {
        var fixture = village(helper, 1_200_000, 0);
        var level = helper.getLevel();
        var stack = ExplorationMaps.create(level, fixture.origin, StructureTags.VILLAGE,
                MapDecorationTypes.WOODLAND_MANSION, (byte) 2, 0, false);
        var copy = stack.copy();
        var id = stack.get(DataComponents.MAP_ID);
        var pending = MapItem.getSavedData(stack, level);
        helper.assertTrue(stack.is(Items.FILLED_MAP) && pending != null && pending.locked,
                "Map loot must return immediately without an ordinary terrain-update search");
        helper.assertTrue(stack.getOrDefault(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY).decorations().isEmpty(),
                "A pending map must not invent a destination");
        var store = level.getServer().overworld().getDataStorage().computeIfAbsent(ExplorationMaps.FACTORY, "redux_exploration_maps");
        var pendingSave = store.save(new CompoundTag(), level.registryAccess());
        var restoredPending = ExplorationMaps.FACTORY.deserializer().apply(pendingSave, level.registryAccess());
        helper.assertTrue(pendingSave.equals(restoredPending.save(new CompoundTag(), level.registryAccess())),
                "An unfinished map request must survive saved-data serialization");
        helper.runAfterDelay(1, () -> helper.succeedWhen(() -> {
            var resolved = MapItem.getSavedData(copy, level);
            helper.assertTrue(resolved != pending && !resolved.locked, "The queued map must finish on subsequent ticks");
            var expected = MapItemSavedData.createFresh(fixture.target.getX(), fixture.target.getZ(), (byte) 2, true, true, level.dimension());
            helper.assertTrue(resolved.centerX == expected.centerX && resolved.centerZ == expected.centerZ,
                    "The completed map must center on the actual saved structure");
            var marker = copy.get(DataComponents.MAP_DECORATIONS).decorations().get("+");
            helper.assertTrue(marker != null && marker.x() == fixture.target.getX() && marker.z() == fixture.target.getZ(),
                    "A copy made by loot filling must receive the destination marker");
            helper.assertTrue(copy.get(DataComponents.MAP_ID).equals(id), "Map completion must retain the shared map ID");
            helper.assertTrue(fixture.start.getReferences() == 0, "A map with skip-existing disabled must leave reference counts alone");
            var serialized = store.save(new CompoundTag(), level.registryAccess());
            var restored = ExplorationMaps.FACTORY.deserializer().apply(serialized, level.registryAccess());
            helper.assertTrue(serialized.equals(restored.save(new CompoundTag(), level.registryAccess())),
                    "Pending and completed map destinations must survive saved-data serialization");
            clean(helper, fixture);
        }));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "explorer_maps", timeoutTicks = 600)
    public void missingTargetFinishesAsUsableMap(GameTestHelper helper) {
        var level = helper.getLevel();
        var stack = ExplorationMaps.create(level, new BlockPos(-1_400_000, 70, -1_400_000), StructureTags.VILLAGE,
                MapDecorationTypes.WOODLAND_MANSION, (byte) 2, 0, false);
        helper.runAfterDelay(1, () -> helper.succeedWhen(() -> {
            var data = MapItem.getSavedData(stack, level);
            helper.assertTrue(data != null && !data.locked, "A failed lookup must release the pending map");
            helper.assertTrue(stack.getOrDefault(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY).decorations().isEmpty(),
                    "A missing structure must not create a false marker");
        }));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "explorer_maps", timeoutTicks = 600)
    public void mapsRespectPreviouslyReferencedStarts(GameTestHelper helper) {
        var fixture = village(helper, 1_600_000, 1);
        var search = StructureLocateSearch.start(helper.getLevel(), HolderSet.direct(fixture.holder), fixture.origin, 0, true);
        helper.succeedWhen(() -> {
            helper.assertTrue(search.result().isDone(), "A skipped candidate must finish");
            helper.assertTrue(search.result().getNow(null) == null, "Explorer maps must skip previously referenced starts when requested");
            clean(helper, fixture);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "explorer_maps", timeoutTicks = 600)
    public void mapsReferenceOnlyTheirChosenStart(GameTestHelper helper) {
        var fixture = village(helper, 1_800_000, 0);
        var search = StructureLocateSearch.start(helper.getLevel(), HolderSet.direct(fixture.holder), fixture.origin, 0, true);
        helper.assertTrue(fixture.start.getReferences() == 0, "A queued request must not reference the start early");
        helper.succeedWhen(() -> {
            helper.assertTrue(search.result().isDone(), "A saved candidate must finish");
            helper.assertTrue(search.result().getNow(null) != null && fixture.start.getReferences() == 1,
                    "A successful explorer lookup must reference its chosen start exactly once");
            clean(helper, fixture);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "explorer_maps")
    public void missingDestinationTagKeepsEmptyMap(GameTestHelper helper) {
        var stack = ExplorationMaps.create(helper.getLevel(), BlockPos.ZERO,
                TagKey.create(Registries.STRUCTURE, MinecraftRedux.id("missing_map_destination")),
                MapDecorationTypes.WOODLAND_MANSION, (byte) 2, 0, false);
        helper.assertTrue(stack.is(Items.MAP), "Missing destination tags must keep vanilla's empty-map fallback");
        helper.succeed();
    }
}
