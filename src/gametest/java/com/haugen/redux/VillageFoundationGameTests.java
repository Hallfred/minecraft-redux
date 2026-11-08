package com.haugen.redux;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

public class VillageFoundationGameTests implements FabricGameTest {
    private static StructurePoolElement fixture(GameTestHelper helper,String path) {
        var id = ResourceLocation.withDefaultNamespace(path+"/foundation_test");
        var nbt = new CompoundTag();
        nbt.putInt("DataVersion",SharedConstants.getCurrentVersion().getDataVersion().getVersion());
        nbt.put("size",ints(6,3,3));
        nbt.put("entities",new ListTag());
        var palette = new ListTag();
        for (String block : new String[]{"air","cobblestone","grass_block","farmland","water","jigsaw","stone_bricks","oak_planks"}) {
            var state = new CompoundTag();
            state.putString("Name","minecraft:"+block);
            palette.add(state);
        }
        nbt.put("palette",palette);
        var blocks = new ListTag();
        for (int x=0;x<6;x++) for (int y=0;y<3;y++) for (int z=0;z<3;z++) {
            var block = new CompoundTag();
            block.put("pos",ints(x,y,z));
            int state = y==0 && z==0 ? new int[]{1,2,3,4,6,7}[x] : 0;
            if (x==0 && y==1 && z==1) state=1; // Floor over explicit basement air.
            if (x==1 && y==2 && z==1) state=7; // An overhanging roof, not a foundation.
            if (x==5 && y==1 && z==2) {
                state=5;
                var marker = new CompoundTag();
                marker.putString("id","minecraft:jigsaw");
                marker.putString("name","minecraft:building_entrance");
                marker.putString("target","minecraft:building_entrance");
                marker.putString("pool","minecraft:empty");
                marker.putString("joint","aligned");
                marker.putString("final_state","minecraft:air");
                block.put("nbt",marker);
            }
            block.putInt("state",state);
            blocks.add(block);
        }
        nbt.put("blocks",blocks);
        helper.getLevel().getStructureManager().getOrCreate(id).load(helper.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK),nbt);
        return StructurePoolElement.single(id.toString()).apply(StructureTemplatePool.Projection.RIGID);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void housesAndFarmsHaveShortFoundationsAcrossChunkEdgesAndRotations(GameTestHelper helper) {
        var level = helper.getLevel();
        var templates = level.getStructureManager();
        for (String path : new String[]{"village/plains/houses","village/plains/zombie/houses","village/plains/farms"}) {
            var element = fixture(helper,path);
            for (var rotation : Rotation.values()) {
                var origin = new BlockPos(8191+rotation.ordinal()*32,110,8191+(path.contains("zombie")?64:path.endsWith("farms")?128:0));
                var cobble = origin;
                var soil = origin.offset(new BlockPos(1,0,0).rotate(rotation));
                var crop = origin.offset(new BlockPos(2,0,0).rotate(rotation));
                var water = origin.offset(new BlockPos(3,0,0).rotate(rotation));
                var brick = origin.offset(new BlockPos(4,0,0).rotate(rotation));
                var timber = origin.offset(new BlockPos(5,0,0).rotate(rotation));
                for (int x=0;x<6;x++) for (int z=0;z<3;z++) for (int depth=1;depth<=5;depth++) {
                    level.setBlock(origin.offset(new BlockPos(x,-depth,z).rotate(rotation)),Blocks.AIR.defaultBlockState(),2);
                }
                // A slope under one edge; natural earth is embedded, hard rock remains intact.
                level.setBlock(cobble.below(3),Blocks.DIRT.defaultBlockState(),2);
                level.setBlock(cobble.below(4),Blocks.STONE.defaultBlockState(),2);
                level.setBlock(brick.below(),Blocks.CHEST.defaultBlockState(),2);
                var box = element.getBoundingBox(templates,origin,rotation);
                for (int cx=box.minX()>>4;cx<=box.maxX()>>4;cx++) for (int cz=box.minZ()>>4;cz<=box.maxZ()>>4;cz++) {
                    var chunk = new BoundingBox(cx*16,level.getMinBuildHeight(),cz*16,cx*16+15,level.getMaxBuildHeight()-1,cz*16+15);
                    helper.assertTrue(element.place(templates,level,level.structureManager(),level.getChunkSource().getGenerator(),origin,origin,
                            rotation,chunk,RandomSource.create(1),LiquidSettings.IGNORE_WATERLOGGING,false),"Fixture must place");
                }
                for (int depth=1;depth<=4;depth++) {
                    if (depth<4) helper.assertTrue(level.getBlockState(cobble.below(depth)).is(Blocks.COBBLESTONE),"Stone supports must join the slope");
                    helper.assertTrue(level.getBlockState(soil.below(depth)).is(Blocks.DIRT),"Grass bases must extend as dirt");
                    helper.assertTrue(level.getBlockState(crop.below(depth)).is(Blocks.DIRT),"Farmland must have soil beneath it");
                    helper.assertTrue(level.getBlockState(water.below(depth)).is(Blocks.DIRT),"Farm channels must have sealed soil underneath");
                    helper.assertTrue(level.getBlockState(timber.below(depth)).is(Blocks.OAK_PLANKS),"Timber foundations must retain their material");
                }
                helper.assertTrue(level.getBlockState(cobble.below(4)).is(Blocks.STONE),"Hard terrain must remain intact");
                helper.assertTrue(level.getBlockState(brick.below()).is(Blocks.CHEST) && level.getBlockState(brick.below(2)).isAir(),
                        "Supports must stop at existing construction and block entities");
                helper.assertTrue(level.getBlockState(soil.below(5)).isAir(),"Supports must stop after four blocks");
                helper.assertTrue(level.getBlockState(origin.offset(new BlockPos(0,0,1).rotate(rotation))).isAir(),"Authored basement air must remain empty");
                helper.assertTrue(level.getBlockState(origin.offset(new BlockPos(1,0,1).rotate(rotation))).isAir(),"Roof overhangs must not grow pillars");
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void uploadedFarmsHaveSoilBelowTheirBases(GameTestHelper helper) {
        var level = helper.getLevel();
        for (boolean abandoned : new boolean[]{false,true}) {
            var pool = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL).get(ResourceLocation.withDefaultNamespace(
                    "village/plains/"+(abandoned?"zombie/":"")+"houses"));
            var farm = pool.getShuffledTemplates(RandomSource.create(1)).stream().filter(piece->piece.toString().contains("_farm_")).findFirst().orElseThrow();
            var encoded = StructurePoolElement.CODEC.encodeStart(level.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE),farm)
                    .getOrThrow().getAsJsonObject();
            int basement = encoded.has("basement_depth") ? encoded.get("basement_depth").getAsInt() : 0;
            var origin = new BlockPos(10240,110,10240+(abandoned?64:0));
            var box = farm.getBoundingBox(level.getStructureManager(),origin,Rotation.NONE);
            for (int x=box.minX();x<=box.maxX();x++) for (int z=box.minZ();z<=box.maxZ();z++) for (int depth=1;depth<=5;depth++) {
                level.setBlock(new BlockPos(x,origin.getY()-basement-depth,z),Blocks.AIR.defaultBlockState(),2);
            }
            helper.assertTrue(farm.place(level.getStructureManager(),level,level.structureManager(),level.getChunkSource().getGenerator(),origin,origin,
                    Rotation.NONE,BoundingBox.infinite(),RandomSource.create(1),LiquidSettings.IGNORE_WATERLOGGING,false),"Uploaded farm must place");
            int soil = 0;
            for (int x=box.minX();x<=box.maxX();x++) for (int z=box.minZ();z<=box.maxZ();z++) {
                if (level.getBlockState(new BlockPos(x,origin.getY()-basement-1,z)).is(Blocks.DIRT)) soil++;
            }
            helper.assertTrue(soil>0,"Uploaded farms must actually gain soil beneath their template bases: "+farm);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void foundationScopeAndBuildLimitAreRespected(GameTestHelper helper) {
        var level = helper.getLevel();
        for (String path : new String[]{"village/plains/town_centers","village/plains/streets","piglin_camp/houses"}) {
            var element = fixture(helper,path);
            var origin = new BlockPos(9000,100,9000+path.length()*16);
            element.place(level.getStructureManager(),level,level.structureManager(),level.getChunkSource().getGenerator(),origin,origin,
                    Rotation.NONE,BoundingBox.infinite(),RandomSource.create(1),LiquidSettings.IGNORE_WATERLOGGING,false);
            helper.assertTrue(level.getBlockState(origin.below()).isAir(),"Only village houses and farms must receive foundations: "+path);
        }
        var element = fixture(helper,"village/plains/houses");
        var origin = new BlockPos(9216,level.getMinBuildHeight()+1,9216);
        // The existing superflat ground here is cleared just at the support position.
        level.setBlock(origin.below(),Blocks.AIR.defaultBlockState(),2);
        element.place(level.getStructureManager(),level,level.structureManager(),level.getChunkSource().getGenerator(),origin,origin,
                Rotation.NONE,BoundingBox.infinite(),RandomSource.create(1),LiquidSettings.IGNORE_WATERLOGGING,false);
        helper.assertTrue(level.getBlockState(origin.below()).is(Blocks.COBBLESTONE),"A foundation may reach, but never exceed, the bottom build boundary");
        helper.succeed();
    }

    private static ListTag ints(int... values) {
        var result = new ListTag();
        for (int value : values) result.add(IntTag.valueOf(value));
        return result;
    }
}
