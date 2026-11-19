package com.haugen.redux;

import com.haugen.redux.content.biome.ThemedBlocks;
import com.haugen.redux.content.stone.StoneContent;
import com.haugen.redux.registry.ReduxBiomes;
import com.haugen.redux.registry.ReduxEntities;
import com.haugen.redux.worldgen.LandscapeFeature;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

public class ThemedBiomeGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void ancientTreesGrowSupportedFoliageAndRejectObstructions(GameTestHelper helper) {
        Terrain grown = null;
        for (int seed = 0; seed < 256 && grown == null; seed++) {
            var forest = new Terrain(helper.getLevel(), "ancient_forest", 85, Blocks.PODZOL);
            forest.place(false, seed);
            if (forest.blocks.values().stream().anyMatch(state -> state.is(net.minecraft.tags.BlockTags.LOGS))) grown = forest;
        }
        helper.assertTrue(grown != null, "Registered ancient-tree placement never produced a tree");
        var forest = grown;
        var wood = forest.blocks.entrySet().stream().filter(entry -> entry.getValue().is(net.minecraft.tags.BlockTags.LOGS))
                .map(Map.Entry::getKey).collect(java.util.stream.Collectors.toSet());
        var start = wood.stream().min(java.util.Comparator.comparingInt(BlockPos::getY)).orElseThrow();
        var visited = new java.util.HashSet<BlockPos>();
        var queue = new java.util.ArrayDeque<BlockPos>();
        visited.add(start); queue.add(start);
        while (!queue.isEmpty()) {
            var pos = queue.removeFirst();
            for (var direction : Direction.values()) {
                var next = pos.relative(direction);
                if (wood.contains(next) && visited.add(next)) queue.addLast(next);
            }
        }
        helper.assertTrue(visited.containsAll(wood), "A generated tree left disconnected roots or branches");
        int leaves = 0;
        for (var entry : forest.blocks.entrySet()) if (entry.getValue().is(net.minecraft.tags.BlockTags.LEAVES)) {
            leaves++;
            helper.assertTrue(entry.getValue().getValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE) < 7,
                    "Generated foliage would immediately decay without supporting wood");
        }
        helper.assertTrue(leaves > 0, "Tree generation produced a bare trunk");
        for (int seed = 0; seed < 32; seed++) {
            var blocked = new Terrain(helper.getLevel(), "ancient_forest", 85, Blocks.PODZOL);
            for (int x = -16; x <= 31; x++) for (int z = -16; z <= 31; z++)
                blocked.blocks.put(new BlockPos(x, 90, z), Blocks.BRICKS.defaultBlockState());
            blocked.place(false, seed);
            helper.assertTrue(blocked.count(Blocks.OAK_LOG) == 0, "Rejected trees left partial trunks beneath an obstruction");
            for (int x = -16; x <= 31; x++) for (int z = -16; z <= 31; z++)
                helper.assertTrue(blocked.get(new BlockPos(x, 90, z)).is(Blocks.BRICKS), "Tree generation overwrote existing construction");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void caveVegetationUsesValidPlantsAndFitsLargeChambers(GameTestHelper helper) {
        var configured = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var generator = helper.getLevel().getChunkSource().getGenerator();
        var dripleaf = configured.get(MinecraftRedux.id("cave/thermal/dripleaf"));
        var level = helper.getLevel();
        var plantOrigin = helper.absolutePos(new BlockPos(1, 2, 1));
        for (var ground : java.util.List.of(Blocks.CLAY, Blocks.MOSS_BLOCK, Blocks.DIRT, Blocks.BLACKSTONE)) {
            boolean wet = ground == Blocks.DIRT;
            level.setBlock(plantOrigin.below(), ground.defaultBlockState(), 2);
            level.setBlock(plantOrigin, (wet ? Blocks.WATER : Blocks.AIR).defaultBlockState(), 2);
            level.setBlock(plantOrigin.above(), (wet ? Blocks.WATER : Blocks.AIR).defaultBlockState(), 2);
            level.setBlock(plantOrigin.above(2), Blocks.AIR.defaultBlockState(), 2);
            boolean placed = dripleaf.place(level, generator, RandomSource.create(7), plantOrigin);
            if (ground == Blocks.BLACKSTONE) {
                helper.assertTrue(!placed && level.isEmptyBlock(plantOrigin), "Dripleaf must reject dry blackstone");
                continue;
            }
            var lower = level.getBlockState(plantOrigin);
            var upper = level.getBlockState(plantOrigin.above());
            helper.assertTrue(placed && lower.is(Blocks.SMALL_DRIPLEAF) && upper.is(Blocks.SMALL_DRIPLEAF)
                    && level.isEmptyBlock(plantOrigin.above(2)), "Small dripleaf must have exactly two halves on " + ground);
            helper.assertTrue(lower.getValue(net.minecraft.world.level.block.DoublePlantBlock.HALF)
                    == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER
                    && upper.getValue(net.minecraft.world.level.block.DoublePlantBlock.HALF)
                    == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER, "Dripleaf halves are malformed");
            helper.assertTrue(lower.canSurvive(level, plantOrigin) && upper.canSurvive(level, plantOrigin.above()),
                    "Both dripleaf halves need valid support");
            helper.assertTrue(lower.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED) == wet
                    && upper.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED) == wet,
                    "Dripleaf must preserve the water in each occupied block");
        }
        var origin = new BlockPos(8, 16, 8);
        long logs = 0, leaves = 0;
        for (int seed = 0; seed < 64; seed++) {
            var terrain = new Terrain(helper.getLevel(), "tropical_basin", 16, Blocks.MOSS_BLOCK);
            // A roof makes this a bounded underground chamber, rather than an outdoor tree fixture.
            for (int x = -8; x < 25; x++) for (int z = -8; z < 25; z++)
                terrain.blocks.put(new BlockPos(x, 32, z), Blocks.STONE.defaultBlockState());
            configured.get(MinecraftRedux.id("cave/jungle/trees")).place(terrain.level, generator,
                    RandomSource.create(seed * 341873128712L + 132897987541L), origin);
            logs += terrain.blocks.values().stream().filter(block -> block.is(net.minecraft.tags.BlockTags.LOGS)).count();
            leaves += terrain.blocks.values().stream().filter(block -> block.is(net.minecraft.tags.BlockTags.LEAVES)).count();
        }
        helper.assertTrue(logs > 0 && leaves > 0, "Underground jungle trees must grow in chambers with sufficient headroom");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vanillaBambooHoldsWaterAndCanGrowThroughIt(GameTestHelper helper) {
        var level = helper.getLevel();
        var wet = net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(pos.below(), ThemedBlocks.PEAT_MUD.defaultBlockState());
        for (int dy = 0; dy < 4; dy++) level.setBlockAndUpdate(pos.above(dy), Blocks.WATER.defaultBlockState());
        BlockState bamboo = Blocks.BAMBOO.defaultBlockState().setValue(wet, true);
        level.setBlockAndUpdate(pos, bamboo);
        helper.assertTrue(bamboo.canSurvive(level, pos) && bamboo.getFluidState().isSource(), "Regular bamboo must hold source water on peat");
        ((net.minecraft.world.level.block.BonemealableBlock)Blocks.BAMBOO).performBonemeal(level, RandomSource.create(0), pos, bamboo);
        helper.assertTrue(level.getBlockState(pos.above()).is(Blocks.BAMBOO) && level.getBlockState(pos.above()).getValue(wet), "Bonemeal must grow bamboo through water");
        ((net.minecraft.world.level.block.BonemealableBlock)Blocks.BAMBOO).performBonemeal(level, RandomSource.create(0), pos, bamboo);
        helper.assertTrue(level.getBlockState(pos.above(2)).is(Blocks.BAMBOO), "Repeated bonemeal on the base must grow the submerged tip");
        var waterloggable = (net.minecraft.world.level.block.SimpleWaterloggedBlock)Blocks.BAMBOO;
        ItemStack bucket = waterloggable.pickupBlock(helper.makeMockPlayer(GameType.SURVIVAL), level, pos, bamboo);
        helper.assertTrue(bucket.is(Items.WATER_BUCKET) && level.getBlockState(pos).is(Blocks.BAMBOO) && !level.getBlockState(pos).getValue(wet), "A bucket must drain the bamboo without replacing it");
        helper.assertTrue(waterloggable.placeLiquid(level, pos, level.getBlockState(pos), net.minecraft.world.level.material.Fluids.WATER.getSource(false)), "Water buckets must refill the same bamboo block");
        level.destroyBlock(pos, false);
        helper.assertTrue(level.getBlockState(pos).is(Blocks.WATER), "Breaking waterlogged bamboo must leave water behind");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void slopesAndSoilStayNaturalAcrossChunkBorders(GameTestHelper helper) {
        for (String theme : java.util.List.of("grapevine_fields", "cypress_fields", "tropical_basin")) {
            int height = theme.equals("tropical_basin") ? 82 : 105;
            Terrain forward = new Terrain(helper.getLevel(), theme, height, Blocks.GRASS_BLOCK, 1234, 4);
            Terrain reverse = new Terrain(helper.getLevel(), theme, height, Blocks.GRASS_BLOCK, 1234, 4);
            Terrain otherSeed = new Terrain(helper.getLevel(), theme, height, Blocks.GRASS_BLOCK, 8765, 4);
            for (int origin : new int[]{-16, 0, 16}) { forward.placeAt(true, 7, origin, 0); otherSeed.placeAt(true, 7, origin, 0); }
            for (int origin : new int[]{16, 0, -16}) reverse.placeAt(true, 99, origin, 0);
            helper.assertTrue(forward.blocks.equals(reverse.blocks), "Terrain must not depend on chunk order or feature RNG: " + theme);
            helper.assertTrue(!forward.blocks.equals(otherSeed.blocks), "World seeds must change terrain detail: " + theme);
            if (theme.equals("grapevine_fields")) {
                helper.assertTrue(forward.count(Blocks.GRASS_BLOCK) > 0 && forward.count(Blocks.COARSE_DIRT) > 0,
                        "Grapevine terraces need mixed grass patches and exposed soil");
                forward.blocks.forEach((pos, state) -> {
                    if (state.is(Blocks.GRASS_BLOCK)) helper.assertTrue(pos.getY() == forward.surface(pos.getX(), pos.getZ()) - 1,
                            "Grass patches must stay on the surface");
                });
            }
            for (int x = -15; x < 31; x++) for (int z = 1; z < 15; z++) {
                int top = forward.surface(x, z);
                helper.assertTrue(Math.abs(top - forward.surface(x + 1, z)) <= 3, "Artificial slope wall at " + theme + " x=" + x);
            }
        }
        Terrain cave = new Terrain(helper.getLevel(), "grapevine_fields", 103, Blocks.GRASS_BLOCK);
        BlockPos air = new BlockPos(8, 98, 8);
        cave.blocks.put(air, Blocks.AIR.defaultBlockState()); cave.place(true, 7);
        helper.assertTrue(cave.get(air).isAir(), "Deep soil must not fill existing caves");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void peatCanBeHoedAndSupportsAcceleratedCrops(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(pos, ThemedBlocks.PEAT_MUD.defaultBlockState());
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_HOE));
        UseBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        helper.assertTrue(level.getBlockState(pos).is(ThemedBlocks.PEAT_FARMLAND), "Hoe must till peat into peat farmland");
        level.setBlockAndUpdate(pos.east(), Blocks.WATER.defaultBlockState());
        level.setBlockAndUpdate(pos.above(2), Blocks.GLOWSTONE.defaultBlockState());
        var crop = Blocks.WHEAT.defaultBlockState();
        helper.assertTrue(crop.canSurvive(level, pos.above()), "Wheat must survive on peat farmland");
        int peatAge = 0, normalAge = 0;
        for (int trial = 0; trial < 128; trial++) {
            for (boolean peat : new boolean[]{false, true}) {
                level.setBlockAndUpdate(pos, (peat ? ThemedBlocks.PEAT_FARMLAND : Blocks.FARMLAND).defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                level.setBlockAndUpdate(pos.above(), crop);
                var random = RandomSource.create(trial);
                for (int tick = 0; tick < 12; tick++) {
                    level.getBlockState(pos).randomTick(level, pos, random);
                    level.getBlockState(pos.above()).randomTick(level, pos.above(), random);
                }
                int age = level.getBlockState(pos.above()).getValue(CropBlock.AGE);
                if (peat) peatAge += age; else normalAge += age;
            }
        }
        helper.assertTrue(peatAge > normalAge * 1.4, "Moist peat should grow crops faster: " + peatAge + " vs " + normalAge);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "themed_lightning", timeoutTicks = 40)
    public void actualLightningConvertsScorchedSand(GameTestHelper helper) {
        helper.setBiome(ReduxBiomes.SCORCHED_DUNES);
        var level = helper.getLevel();
        BlockPos sand = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(sand.below(), Blocks.RED_SANDSTONE.defaultBlockState());
        level.setBlockAndUpdate(sand, Blocks.RED_SAND.defaultBlockState());
        var bolt = EntityType.LIGHTNING_BOLT.create(level);
        bolt.setVisualOnly(true); bolt.moveTo(Vec3.atBottomCenterOf(sand.above())); level.addFreshEntity(bolt);
        helper.runAtTickTime(5, () -> {
            helper.assertTrue(level.getBlockState(sand).is(ThemedBlocks.FULGURITE), "Lightning mixin must form lightning glass");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "themed_night", timeoutTicks = 280)
    public void undergrowthChangesRealLightBetweenNightAndDay(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos moss = helper.absolutePos(new BlockPos(4, 3, 4));
        // Keep unrelated light sources from other test structures out of the measurement.
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = -2; y <= 3; y++)
            level.setBlockAndUpdate(moss.offset(x, y, z), (Math.abs(x) == 3 || Math.abs(z) == 3 || y == -2 || y == 3 ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        level.setDayTime(18000);
        level.setBlockAndUpdate(moss, ThemedBlocks.LUMINOUS_MOSS.defaultBlockState());
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(level.getBlockState(moss).getLightEmission() > 0, "Moss must glow at night");
            helper.assertTrue(level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, moss.above()) > 0, "Moss must illuminate neighboring air, not only report an emissive state");
            level.setDayTime(1000); level.scheduleTick(moss, ThemedBlocks.LUMINOUS_MOSS, 1);
        });
        helper.runAtTickTime(250, () -> {
            helper.assertTrue(level.getBlockState(moss).getLightEmission() == 0, "Moss must stop glowing during daytime");
            helper.assertTrue(level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, moss.above()) == 0, "Daytime light must also leave the light engine: " + level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, moss.above()));
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void goldenGrassIsOneBlockAndCollectsWithShears(GameTestHelper helper) {
        var grass = com.haugen.redux.content.plant.BiomePlants.GOLDEN_GRASS;
        var level = helper.getLevel();
        BlockPos p = helper.absolutePos(new BlockPos(2, 2, 2));
        for (Block soil : java.util.List.of(Blocks.SAND, Blocks.GRASS_BLOCK, Blocks.TERRACOTTA,
                Blocks.WHITE_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.CLAY, StoneContent.LIMESTONE.base())) {
            level.setBlock(p.below(), soil.defaultBlockState(), 3);
            helper.assertTrue(grass.defaultBlockState().canSurvive(level, p), "Golden Grass must survive on " + soil);
            level.setBlock(p, grass.defaultBlockState(), 3);
            helper.assertTrue(level.getBlockState(p.above()).isAir(), "Golden Grass must occupy one block");
            var drops = Block.getDrops(grass.defaultBlockState(), level, p, null, null, new ItemStack(Items.SHEARS));
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(grass.asItem()), "Shears must collect Golden Grass");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 220)
    public void penguinsRemainHealthyInPowderSnow(GameTestHelper helper) {
        for (int x = 1; x <= 6; x++) for (int z = 1; z <= 3; z++) {
            helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            helper.setBlock(new BlockPos(x, 2, z), Blocks.POWDER_SNOW);
            helper.setBlock(new BlockPos(x, 3, z), Blocks.POWDER_SNOW);
        }
        var penguin = helper.spawn(com.haugen.redux.registry.ReduxEntities.PENGUIN.get(), new BlockPos(2, 2, 2));
        var pig = helper.spawn(EntityType.PIG, new BlockPos(5, 2, 2));
        // Freezing runs in the AI-enabled living tick; immobilize them without disabling that tick.
        penguin.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
        pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
        penguin.setNoGravity(true); pig.setNoGravity(true);
        helper.assertTrue(!penguin.canFreeze(), "Penguins must use vanilla freezing immunity");
        helper.onEachTick(() -> {
            penguin.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, -0.01, 0));
            pig.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, -0.01, 0));
        });
        helper.runAtTickTime(190, () -> {
            helper.assertTrue(pig.getTicksFrozen() > 0 && pig.getHealth() < pig.getMaxHealth(), "Control animal must experience real powder-snow freezing: frozen=" + pig.getTicksFrozen() + " health=" + pig.getHealth() + " pos=" + pig.blockPosition());
            helper.assertTrue(penguin.getTicksFrozen() == 0 && penguin.getHealth() == penguin.getMaxHealth(), "Penguins must remain unfrozen and unharmed");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wetlandHillsBecomeFlatFloodplains(GameTestHelper helper) {
        for (String theme : java.util.List.of("marsh", "bamboo_wetlands")) {
            long water = 0;
            for (int height : new int[]{67, 85, 105}) for (long seed : new long[]{1, 1234, -2026}) {
                Terrain terrain = new Terrain(helper.getLevel(), theme, height, Blocks.GRASS_BLOCK, seed, 4);
                Terrain reverse = new Terrain(helper.getLevel(), theme, height, Blocks.GRASS_BLOCK, seed, 4);
                for (int origin : new int[]{-16, 0, 16}) terrain.placeAt(true, 7, origin, 0);
                for (int origin : new int[]{16, 0, -16}) reverse.placeAt(true, 99, origin, 0);
                helper.assertTrue(terrain.blocks.equals(reverse.blocks), "Wetland floors must match across chunk order and feature RNG");
                int lowest = 100, highest = 0;
                for (int x = -15; x < 31; x++) for (int z = 1; z < 15; z++) {
                    int floor = terrain.surface(x, z);
                    lowest = Math.min(lowest, floor); highest = Math.max(highest, floor);
                    helper.assertTrue(floor >= 57 && floor <= 66, "Wetland hills should become low floodplains: " + theme + " y=" + floor);
                    helper.assertTrue(Math.abs(floor - terrain.surface(x + 1, z)) <= 1, "Wetland channels should have gentle banks");
                }
                helper.assertTrue(highest - lowest <= 7, "Wetland interiors must remain mostly flat");
                water += terrain.count(Blocks.WATER);
                terrain.blocks.forEach((p, state) -> {
                    if (state.is(Blocks.WATER)) helper.assertTrue(p.getY() < 63, "Wetland water must share sea level");
                });
            }
            helper.assertTrue(water > 2000, "Wetlands need substantial standing water: " + theme);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wetlandBanksGraduallyMeetNeighboringHills(GameTestHelper helper) {
        for (String theme : java.util.List.of("marsh", "bamboo_wetlands")) {
            Terrain terrain = new Terrain(helper.getLevel(), theme, 90, Blocks.GRASS_BLOCK);
            terrain.biomeBoundaryX = 32;
            for (int origin : new int[]{-32, -16, 0, 16}) terrain.placeAt(true, 7, origin, 0);
            helper.assertTrue(terrain.surface(-31, 8) < 67, "Wetland interiors should be low even beside a hill");
            helper.assertTrue(terrain.surface(31, 8) >= 88, "Wetland banks should rejoin neighboring terrain");
            for (int x = -31; x < 32; x++)
                helper.assertTrue(Math.abs(terrain.surface(x, 8) - terrain.surface(x + 1, 8)) <= 3, "Wetland borders must slope instead of forming walls");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void pumpkinPatchesFollowDryGroundAndAvoidWater(GameTestHelper helper) {
        var feature = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .get(MinecraftRedux.id("pumpkin_patch_feature"));
        Terrain dry = new Terrain(helper.getLevel(), "marsh", 85, Blocks.GRASS_BLOCK, 1234, 3);
        Terrain wet = new Terrain(helper.getLevel(), "marsh", 85, Blocks.MUD);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++)
            wet.blocks.put(new BlockPos(x, 85, z), Blocks.WATER.defaultBlockState());
        for (int seed = 0; seed < 24; seed++) {
            feature.place(dry.level, helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed), new BlockPos(8, 85, 8));
            feature.place(wet.level, helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed), new BlockPos(8, 85, 8));
        }
        helper.assertTrue(dry.count(Blocks.PUMPKIN) > 5, "Pumpkin patches must still grow on uneven dry ground");
        helper.assertTrue(wet.count(Blocks.PUMPKIN) == 0, "Pumpkins must not replace water or float above it");
        dry.blocks.forEach((pos, state) -> {
            if (state.is(Blocks.PUMPKIN)) helper.assertTrue(dry.get(pos.below()).is(Blocks.GRASS_BLOCK), "Pumpkins need soil directly below them");
        });
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void tropicalVinesRemainAttachedToTheirCanopies(GameTestHelper helper) {
        Terrain forest = new Terrain(helper.getLevel(), "tropical_basin", 85, Blocks.GRASS_BLOCK);
        for (int x = 3; x <= 12; x++) for (int z = 3; z <= 12; z++)
            forest.blocks.put(new BlockPos(x, 97, z), Blocks.JUNGLE_LEAVES.defaultBlockState());
        for (int seed = 0; seed < 12; seed++) forest.place(false, seed);
        helper.assertTrue(forest.count(Blocks.VINE) > 0, "Tropical tree canopies should have occasional vines");
        forest.blocks.forEach((pos, state) -> {
            if (!state.is(Blocks.VINE)) return;
            helper.assertTrue(state.canSurvive(forest.level, pos), "Vines need a supported face or strand above");
            BlockPos top = pos;
            while (forest.get(top.above()).is(Blocks.VINE)) top = top.above();
            boolean attached = false;
            for (var face : net.minecraft.core.Direction.Plane.HORIZONTAL)
                if (state.getValue(net.minecraft.world.level.block.VineBlock.getPropertyForFace(face))
                        && forest.get(top.relative(face)).is(net.minecraft.tags.BlockTags.LEAVES)) attached = true;
            helper.assertTrue(attached, "Each vine strand needs a real canopy attachment");
        });
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void loweringTerrainClearsVeinOresAndVines(GameTestHelper helper) {
        Terrain basin = new Terrain(helper.getLevel(), "tropical_basin", 105, Blocks.GRASS_BLOCK);
        var debris = java.util.List.of(Blocks.COPPER_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.RAW_IRON_BLOCK, Blocks.RAW_COPPER_BLOCK, Blocks.VINE, Blocks.PUMPKIN);
        for (int i = 0; i < debris.size(); i++) basin.blocks.put(new BlockPos(6 + i, 101, 8), debris.get(i).defaultBlockState());
        BlockPos deepOre = new BlockPos(8, 50, 8);
        basin.blocks.put(deepOre, Blocks.DIAMOND_ORE.defaultBlockState());
        basin.place(true, 7);
        for (int i = 0; i < debris.size(); i++) helper.assertTrue(basin.get(new BlockPos(6 + i, 101, 8)).isAir(), "Lowered terrain must not leave floating " + debris.get(i));
        helper.assertTrue(basin.get(deepOre).is(Blocks.DIAMOND_ORE), "Underground ores must remain available");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void pillarsHaveContinuousSupportedStone(GameTestHelper helper) {
        for (String theme : java.util.List.of("cypress_fields", "marble_cliffs")) for (int seed = 0; seed < 48; seed++) {
            Terrain terrain = new Terrain(helper.getLevel(), theme, 85, Blocks.GRASS_BLOCK, seed, 0);
            boolean placed = new com.haugen.redux.worldgen.StonePillarFeature().place(
                    net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.INSTANCE,
                    terrain.level, helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed), new BlockPos(8, 85, 8));
            helper.assertTrue(placed && !terrain.blocks.isEmpty(), "Pillar placement must produce geometry before support is checked");
            terrain.blocks.forEach((pos, state) -> {
                if (pos.getY() >= 85) helper.assertTrue(!terrain.get(pos.below()).isAir(), "Pillar blocks need continuous support: " + pos);
            });
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void basaltIronVeinsReplaceOnlyBasaltAndHaveNormalIronDrops(GameTestHelper helper) {
        var level = helper.getLevel();
        for (int x = 2; x <= 14; x++) for (int y = 2; y <= 14; y++) for (int z = 2; z <= 14; z++)
            helper.setBlock(new BlockPos(x, y, z), x <= 5 ? Blocks.DEEPSLATE : Blocks.SMOOTH_BASALT);
        var feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(MinecraftRedux.id("ores/basalt_iron_veins"));
        for (int seed = 0; seed < 8; seed++) feature.place(level, level.getChunkSource().getGenerator(),
                RandomSource.create(seed * 341873128712L), helper.absolutePos(new BlockPos(8, 8, 8)));
        int ore = 0;
        for (int x = 2; x <= 14; x++) for (int y = 2; y <= 14; y++) for (int z = 2; z <= 14; z++) {
            var state = level.getBlockState(helper.absolutePos(new BlockPos(x, y, z)));
            if (x <= 5) helper.assertTrue(state.is(Blocks.DEEPSLATE), "Basalt veins must leave deepslate intact");
            if (state.is(ThemedBlocks.SMOOTH_BASALT_IRON_ORE)) ore++;
        }
        helper.assertTrue(ore > 5, "Basalt must contain connected iron veins");
        var state = ThemedBlocks.SMOOTH_BASALT_IRON_ORE.defaultBlockState();
        var drops = Block.getDrops(state, level, helper.absolutePos(new BlockPos(8, 8, 8)), null, null, new ItemStack(Items.IRON_PICKAXE));
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(Items.RAW_IRON), "Basalt iron should drop raw iron");
        var silk = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
        var silkDrops = Block.getDrops(state, level, helper.absolutePos(new BlockPos(8, 8, 8)), null, null, silk);
        helper.assertTrue(silkDrops.size() == 1 && silkDrops.getFirst().is(ThemedBlocks.SMOOTH_BASALT_IRON_ORE.asItem()), "Silk Touch should collect basalt iron ore");
        helper.assertTrue(new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(state)
                        && !new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state), "Basalt iron requires at least a stone pickaxe");
        for (var type : java.util.List.of(net.minecraft.world.item.crafting.RecipeType.SMELTING, net.minecraft.world.item.crafting.RecipeType.BLASTING)) {
            var input = new net.minecraft.world.item.crafting.SingleRecipeInput(new ItemStack(ThemedBlocks.SMOOTH_BASALT_IRON_ORE));
            helper.assertTrue(level.getRecipeManager().getAllRecipesFor(type).stream().anyMatch(recipe ->
                    recipe.value().matches(input, level) && recipe.value().getResultItem(level.registryAccess()).is(Items.IRON_INGOT)), "Collected basalt iron must smelt and blast into iron");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void springsStayEnclosedAndRejectUnsafeSitesWithoutPartialWrites(GameTestHelper helper) {
        for (String theme : java.util.List.of("cypress_fields", "calanchi")) {
            boolean wadi = theme.equals("calanchi");
            int height = wadi ? 70 : 85;
            Block sediment = wadi ? Blocks.PACKED_MUD : Blocks.CLAY;
            long water = 0;
            for (long sample = 0; sample < 160; sample++) {
                long seed = sample * 341873128712L;
                var flat = new Terrain(helper.getLevel(), theme, height, sediment);
                flat.placePools(seed);
                water += flat.count(Blocks.WATER);
                flat.blocks.forEach((pos, state) -> {
                    if (!state.is(Blocks.WATER)) return;
                    helper.assertTrue(!flat.get(pos.below()).isAir(), "Spring water needs a complete floor");
                    if (wadi) helper.assertTrue(flat.get(pos.below()).is(Blocks.MUD) && flat.get(pos.above()).isAir(),
                            "Wadi water must be one block deep with a mud bed");
                    for (var side : Direction.Plane.HORIZONTAL)
                        helper.assertTrue(!flat.get(pos.relative(side)).isAir(), "Spring water leaked through its banks");
                });
                var cave = new Terrain(helper.getLevel(), theme, height, sediment);
                for (int x = -12; x <= 27; x++) for (int z = -12; z <= 27; z++)
                    cave.blocks.put(new BlockPos(x, height - (wadi ? 2 : 3), z), Blocks.AIR.defaultBlockState());
                var before = new HashMap<>(cave.blocks);
                cave.placePools(seed);
                helper.assertTrue(cave.blocks.equals(before), "A rejected spring partially excavated a cave ceiling");
                var slope = new Terrain(helper.getLevel(), theme, height, sediment, 1234, 1);
                slope.placePools(seed);
                helper.assertTrue(slope.blocks.isEmpty(), "A steep hillside produced a broken water shelf");
                var boundary = new Terrain(helper.getLevel(), theme, height, sediment);
                boundary.biomeBoundaryX = 8;
                boundary.placePools(seed);
                helper.assertTrue(boundary.blocks.keySet().stream().allMatch(pos -> pos.getX() < 8),
                        "A spring overwrote a neighboring biome");
            }
            helper.assertTrue(water > 0, "Valid basins never produced a spring in " + theme);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void calanchiDensitySeparatesRillsFlatsAndCrests(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var settings = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(
                net.minecraft.resources.ResourceKey.create(Registries.NOISE_SETTINGS, MinecraftRedux.id("continents_overworld")));
        var state = net.minecraft.world.level.levelgen.RandomState.create(settings.value(), registries.lookupOrThrow(Registries.NOISE), 8675309L);
        var bounds = net.minecraft.world.level.LevelHeightAccessor.create(-64, 384);
        var type = net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG;
        for (var key : java.util.List.of(ReduxBiomes.CALANCHI, ReduxBiomes.BIANCANE_FLATS, ReduxBiomes.CALANCHI_CREST)) {
            net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome =
                    registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
            var list = java.util.List.of(com.mojang.datafixers.util.Pair.of(
                    net.minecraft.world.level.biome.Climate.parameters(0, 0, 0, 0, 0, 0, 0), biome));
            var source = net.minecraft.world.level.biome.MultiNoiseBiomeSource.createFromList(
                    new net.minecraft.world.level.biome.Climate.ParameterList<>(list));
            var generator = new net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator(source, settings);
            int minimum = Integer.MAX_VALUE, maximum = Integer.MIN_VALUE;
            for (int x = 0; x < 144; x += 6) for (int z = 0; z < 144; z += 6) {
                int height = generator.getBaseHeight(x, z, type, bounds, state);
                if (key.equals(ReduxBiomes.CALANCHI) && height > 96) {
                    var column = generator.getBaseColumn(x, z, bounds, state);
                    for (int y = 94; y < height; y++)
                        helper.assertTrue(!column.getBlock(y).isAir(), "The Calanchi rim has a detached shelf at " + x + "," + y + "," + z);
                }
                minimum = Math.min(minimum, height);
                maximum = Math.max(maximum, height);
            }
            String range = key.location() + " sampled Y " + minimum + ".." + maximum;
            if (key.equals(ReduxBiomes.CALANCHI)) helper.assertTrue(minimum >= 65 && minimum <= 74 && maximum >= 100, range);
            else if (key.equals(ReduxBiomes.BIANCANE_FLATS)) helper.assertTrue(minimum >= 65 && maximum >= 75 && maximum <= 84, range);
            else helper.assertTrue(minimum >= 100 && maximum - minimum <= 12, range);
        }
        helper.succeed();
    }

    /** Bounded terrain executes the real feature code against actual block tags and worldgen registries. */
    private static final class Terrain {
        final ServerLevel server;
        final String theme;
        final int height;
        final Block ground;
        final long seed;
        final int slope;
        int biomeBoundaryX = Integer.MAX_VALUE;
        final Map<BlockPos, BlockState> blocks = new HashMap<>();
        final WorldGenLevel level;
        Terrain(ServerLevel server, String theme, int height, Block ground) {
            this(server, theme, height, ground, 1234, 0);
        }
        Terrain(ServerLevel server, String theme, int height, Block ground, long seed, int slope) {
            this.server = server; this.theme = theme; this.height = height; this.ground = ground;
            this.seed = seed; this.slope = slope;
            var manager = new net.minecraft.world.level.biome.BiomeManager((x, y, z) ->
                    server.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(ReduxBiomes.byName(theme)), seed) {
                @Override public net.minecraft.world.level.biome.BiomeManager withDifferentSource(NoiseBiomeSource source) {
                    // This bounded world supplies its own biome field instead of the server's flat-world source.
                    return this;
                }
                @Override public net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> getBiome(BlockPos pos) {
                    return server.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(
                            pos.getX() >= biomeBoundaryX ? Biomes.PLAINS : ReduxBiomes.byName(theme));
                }
            };
            level = (WorldGenLevel)Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(), new Class[]{WorldGenLevel.class}, (proxy, method, args) -> switch (method.getName()) {
                case "getBiomeManager" -> manager;
                case "getBlockState" -> get((BlockPos)args[0]);
                case "getFluidState" -> get((BlockPos)args[0]).getFluidState();
                case "getBlockEntity" -> args.length == 2 ? java.util.Optional.empty() : null;
                case "isEmptyBlock" -> get((BlockPos)args[0]).isAir();
                case "scheduleTick" -> null;
                case "setBlock", "removeBlock", "destroyBlock" -> {
                    BlockPos p = ((BlockPos)args[0]).immutable();
                    if (Math.abs(p.getX()) > 32 || Math.abs(p.getZ()) > 32 || p.getY() < -64 || p.getY() >= 320) throw new AssertionError("Unbounded feature write: " + p);
                    blocks.put(p, args[1] instanceof BlockState s ? s : Blocks.AIR.defaultBlockState()); yield true;
                }
                case "getHeightmapPos" -> { BlockPos p = (BlockPos)args[1]; yield new BlockPos(p.getX(), surface(p.getX(), p.getZ()), p.getZ()); }
                case "getHeight" -> args == null || args.length == 0 ? 384 : surface((int)args[1], (int)args[2]);
                case "getBiome" -> manager.getBiome((BlockPos)args[0]);
                case "registryAccess" -> server.registryAccess();
                case "getLevel" -> server;
                case "getSeed" -> seed;
                case "getRandom" -> RandomSource.create(1234);
                case "getMinBuildHeight" -> -64;
                case "getMaxBuildHeight" -> 320;
                case "getSeaLevel" -> 63;
                case "getMaxLocalRawBrightness", "getRawBrightness", "getBrightness" -> 15;
                case "isStateAtPosition" -> ((java.util.function.Predicate<BlockState>)args[1]).test(get((BlockPos)args[0]));
                case "isFluidAtPosition" -> ((java.util.function.Predicate<net.minecraft.world.level.material.FluidState>)args[1]).test(get((BlockPos)args[0]).getFluidState());
                case "isClientSide" -> false;
                case "ensureCanWrite", "hasChunk", "hasChunkAt", "isAreaLoaded" -> true;
                case "toString" -> "Themed test terrain";
                default -> {
                    if (method.getReturnType() == boolean.class) yield false;
                    if (method.getReturnType() == int.class) yield 0;
                    yield null;
                }
            });
        }
        BlockState get(BlockPos p) {
            int original = height + (slope == 0 ? 0 : Math.floorDiv(p.getX(), slope));
            return blocks.getOrDefault(p, p.getY() == original - 1 ? ground.defaultBlockState() : p.getY() < original - 1 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        int surface(int x, int z) { for (int y = 250; y >= -64; y--) { BlockState s = get(new BlockPos(x, y, z)); if (!s.isAir() && s.getFluidState().isEmpty()) return y + 1; } return -64; }
        long count(Block block) { return blocks.values().stream().filter(s -> s.is(block)).count(); }
        void place(boolean terrain, long seed) { placeAt(terrain, seed, 0, 0); }
        void placePools(long seed) { placeComponents(LandscapeFeature.Stage.POOLS, seed, 0, 0); }
        void placeAt(boolean terrain, long seed, int x, int z) { placeComponents(terrain ? LandscapeFeature.Stage.TERRAIN : LandscapeFeature.Stage.VEGETATION, seed, x, z); }
        void placeComponents(LandscapeFeature.Stage stage, long seed, int x, int z) {
            var biome = server.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(ReduxBiomes.byName(theme)).value();
            for (var step : biome.getGenerationSettings().features()) for (var placed : step) {
                var feature = placed.value().feature().value();
                if (feature.config() instanceof LandscapeFeature.Config config && config.component().stage == stage)
                    placed.value().placeWithBiomeCheck(level, server.getChunkSource().getGenerator(), RandomSource.create(seed++), new BlockPos(x, height, z));
                else if (stage == LandscapeFeature.Stage.VEGETATION
                        && (feature.feature() == net.minecraft.world.level.levelgen.feature.Feature.RANDOM_PATCH
                        || feature.feature() == net.minecraft.world.level.levelgen.feature.Feature.FLOWER))
                    placed.value().placeWithBiomeCheck(level, server.getChunkSource().getGenerator(), RandomSource.create(seed++), new BlockPos(x, height, z));
            }
        }
    }
}
