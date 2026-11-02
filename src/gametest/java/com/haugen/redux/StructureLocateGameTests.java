package com.haugen.redux;

import com.haugen.redux.worldgen.StructureLocateSearch;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.commands.CommandSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class StructureLocateGameTests implements FabricGameTest {
    private static Holder.Reference<Structure> village(GameTestHelper helper) {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getHolderOrThrow(net.minecraft.resources.ResourceKey.create(Registries.STRUCTURE,ResourceLocation.withDefaultNamespace("village_plains")));
    }

    private static void savedStart(GameTestHelper helper, Holder<Structure> holder, ChunkPos pos) {
        var level = helper.getLevel();
        var corner = new BlockPos(pos.getMinBlockX(),70,pos.getMinBlockZ());
        var element = StructurePoolElement.single("minecraft-redux:village/plains/town_centers/well").apply(StructureTemplatePool.Projection.RIGID);
        var piece = new PoolElementStructurePiece(level.getStructureManager(), element, corner,0,Rotation.NONE,
                element.getBoundingBox(level.getStructureManager(),corner,Rotation.NONE), LiquidSettings.APPLY_WATERLOGGING);
        level.getChunk(pos.x,pos.z,ChunkStatus.STRUCTURE_STARTS).setStartForStructure(holder.value(),
                new StructureStart(holder.value(),pos,0,new PiecesContainer(List.of(piece))));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "structure_locate", timeoutTicks = 600)
    public void locateCommandReturnsBeforeSearchingAndReportsSavedStarts(GameTestHelper helper) throws Exception {
        var holder = village(helper);
        var state = helper.getLevel().getChunkSource().getGeneratorState();
        var placement = (RandomSpreadStructurePlacement)state.getPlacementsForStructure(holder).getFirst();
        var origin = new BlockPos(400000,70,400000);
        var candidate = placement.getPotentialStructureChunk(state.getLevelSeed(),origin.getX()>>4,origin.getZ()>>4);
        savedStart(helper,holder,candidate);
        var messages = new ArrayList<Component>();
        CommandSource recipient = new CommandSource() {
            public void sendSystemMessage(Component message) { messages.add(message); }
            public boolean acceptsSuccess() { return true; }
            public boolean acceptsFailure() { return true; }
            public boolean shouldInformAdmins() { return false; }
        };
        var server = helper.getLevel().getServer();
        var source = server.createCommandSourceStack().withSource(recipient).withLevel(helper.getLevel()).withPosition(Vec3.atCenterOf(origin));
        int returned = server.getCommands().getDispatcher().execute("locate structure minecraft:village_plains",source);
        helper.assertTrue(returned==1 && messages.size()==1 && key(messages.getFirst()).equals("commands.minecraft-redux.locate.searching"),
                "Locate must acknowledge the request before doing the search");
        helper.runAfterDelay(1,()->helper.succeedWhen(()-> {
            helper.assertTrue(messages.stream().anyMatch(message -> key(message).equals("commands.locate.structure.success")),
                    "The queued command must eventually return a real saved start");
            helper.assertTrue(messages.stream().anyMatch(message -> message.getString().contains(Integer.toString(candidate.getMinBlockX()))),
                    "The result must contain the saved structure coordinates");
            helper.getLevel().getChunk(candidate.x,candidate.z,ChunkStatus.STRUCTURE_STARTS)
                    .setStartForStructure(holder.value(),StructureStart.INVALID_START);
        }));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "structure_locate", timeoutTicks = 600)
    public void unexploredSearchYieldsAndCancellationReleasesIt(GameTestHelper helper) {
        var holder = village(helper);
        var level = helper.getLevel();
        var search = StructureLocateSearch.start(level,HolderSet.direct(holder),new BlockPos(-600000,70,600000),0);
        helper.assertTrue(!search.result().isDone(),"Searching unexplored terrain must be deferred until subsequent ticks");
        helper.runAfterDelay(2,()-> {
            search.result().cancel(false);
            helper.assertTrue(search.result().isCancelled(),"Pending searches must support cancellation");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "structure_locate", timeoutTicks = 600)
    public void unexploredCandidatesFinishWithoutReportingInvalidStarts(GameTestHelper helper) {
        var search = StructureLocateSearch.start(helper.getLevel(),HolderSet.direct(village(helper)),new BlockPos(-800000,70,-800000),0);
        helper.assertTrue(!search.result().isDone(),"Candidate generation must be deferred");
        helper.succeedWhen(()-> {
            helper.assertTrue(search.result().isDone(),"An unexplored candidate must finish across server ticks");
            helper.assertTrue(!search.result().isCompletedExceptionally() && search.result().getNow(null)==null,
                    "The structure-disabled test world must yield no coordinates for an invalid start");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "structure_locate", timeoutTicks = 600)
    public void concentricSearchFindsARealStartWithoutBlocking(GameTestHelper helper) {
        var level = helper.getLevel();
        var holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(
                net.minecraft.resources.ResourceKey.create(Registries.STRUCTURE,ResourceLocation.withDefaultNamespace("stronghold")));
        var state = level.getChunkSource().getGeneratorState();
        var placement = (net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement)state.getPlacementsForStructure(holder).getFirst();
        var positions = state.getRingPositionsFor(placement);
        var candidate = positions.getFirst();
        savedStart(helper,holder,candidate);
        var search = StructureLocateSearch.start(level,HolderSet.direct(holder),new BlockPos(candidate.getMinBlockX(),70,candidate.getMinBlockZ()),0);
        helper.assertTrue(!search.result().isDone(),"Concentric searches must also be deferred");
        helper.succeedWhen(()-> {
            helper.assertTrue(search.result().isDone(),"Concentric search should complete across ticks");
            var found = search.result().getNow(null);
            helper.assertTrue(found!=null && found.getSecond().equals(holder) && found.getFirst().equals(placement.getLocatePos(candidate)),
                    "The closest actual ring start must be returned");
            level.getChunk(candidate.x,candidate.z,ChunkStatus.STRUCTURE_STARTS).setStartForStructure(holder.value(),StructureStart.INVALID_START);
        });
    }

    private static String key(Component message) {
        return message.getContents() instanceof TranslatableContents contents ? contents.getKey() : "";
    }
}
