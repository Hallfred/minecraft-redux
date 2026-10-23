package com.haugen.redux.test;

import com.haugen.redux.block.ReduxBlocks;
import com.haugen.redux.entity.WarmGoat;
import com.haugen.redux.registry.ReduxBiomes;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class GrapevineGameTests implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE)
	public void suppliedBiomeFeaturesPlaceWithoutRuntimeErrors(GameTestHelper helper) {
		var level = helper.getLevel();
		var registries = level.registryAccess();
		var biomes = registries.registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
		var random = net.minecraft.util.RandomSource.create(2026);
		var generator = level.getChunkSource().getGenerator();
		var origin = helper.absolutePos(new BlockPos(0, 2, 0));
		var climate = registries.registryOrThrow(net.minecraft.core.registries.Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
				.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("overworld")).parameters();
		net.minecraft.world.level.biome.FeatureSorter.buildFeaturesPerStep(climate.values().stream()
				.map(com.mojang.datafixers.util.Pair::getSecond).distinct().toList(), biome -> biome.value().getGenerationSettings().features(), true);
		for (var key : ReduxBiomes.BiomesHashMap.values()) {
			helper.setBiome(key);
			for (var step : biomes.getOrThrow(key).getGenerationSettings().features()) {
				for (var feature : step) {
					if (feature.unwrapKey().orElseThrow().location().getNamespace().equals("minecraft-redux")) {
						feature.value().placeWithBiomeCheck(level, generator, random, origin);
					}
				}
			}
		}
		helper.succeed();
	}
	@GameTest(template = EMPTY_STRUCTURE)
	public void oliveAndCypressSaplingsGrowIntoTheirOwnWood(GameTestHelper helper) {
		var level = helper.getLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(4, 2, 4));
		for (var set : java.util.List.of(ReduxBlocks.OLIVE, ReduxBlocks.CYPRESS)) {
			for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-8, -1, -8), origin.offset(8, 22, 8))) {
				level.setBlock(pos, pos.getY() == origin.getY() - 1 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
			}
			var sapling = (net.minecraft.world.level.block.SaplingBlock)set.sapling;
			level.setBlock(origin, sapling.defaultBlockState(), 3);
			var random = net.minecraft.util.RandomSource.create(42);
			for (int attempt = 0; attempt < 8 && level.getBlockState(origin).is(sapling); attempt++) {
				sapling.performBonemeal(level, random, origin, level.getBlockState(origin));
			}
			int logs = 0, leaves = 0;
			for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-8, 0, -8), origin.offset(8, 22, 8))) {
				var state = level.getBlockState(pos);
				if (state.is(set.log)) logs++;
				if (state.is(set.leaves)) leaves++;
			}
			helper.assertTrue(logs >= 3 && leaves >= 10, set.name + " sapling must grow a leafy tree using its own wood");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void newPlantsSurviveAndDropTheirOwnItems(GameTestHelper helper) {
		var level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
		var plants = new java.util.ArrayList<Block>(java.util.List.of(ReduxBlocks.DESERT_GRASS.get(), ReduxBlocks.SCORCHED_GRASS.get(), ReduxBlocks.LAVENDER.get()));
		ReduxBlocks.SUCCULENTS.forEach(plant -> plants.add(plant.get()));
		for (Block plant : plants) {
			var soil = plant == ReduxBlocks.LAVENDER.get() ? Blocks.GRASS_BLOCK : Blocks.SAND;
			level.setBlock(pos.below(), soil.defaultBlockState(), 3);
			var state = plant.defaultBlockState();
			helper.assertTrue(state.canSurvive(level, pos), plant + " must survive on its intended ground");
			level.setBlock(pos, state, 3);
			var drops = Block.getDrops(state, level, pos, null);
			helper.assertTrue(drops.size() == 1 && drops.getFirst().is(plant.asItem()), plant + " must drop itself");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void snapdragonHasPairedHalvesAndDropsOnceWhenTopBreaks(GameTestHelper helper) {
		var level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
		var flower = ReduxBlocks.SNAPDRAGON.get();
		level.setBlock(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
		level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 3);
		net.minecraft.world.level.block.DoublePlantBlock.placeAt(level, flower.defaultBlockState(), pos, 3);
		helper.assertTrue(level.getBlockState(pos).canSurvive(level, pos) && level.getBlockState(pos.above()).canSurvive(level, pos.above()), "Both snapdragon halves must survive");
		helper.assertTrue(level.getBlockState(pos.above()).getValue(net.minecraft.world.level.block.DoublePlantBlock.HALF)
				== net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER, "Snapdragon must have an upper half");
		level.destroyBlock(pos.above(), true);
		helper.assertTrue(level.isEmptyBlock(pos), "Breaking the upper half must remove the lower half");
		int count = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(2),
				entity -> entity.getItem().is(flower.asItem())).stream().mapToInt(entity -> entity.getItem().getCount()).sum();
		helper.assertTrue(count == 1, "Breaking either snapdragon half must drop exactly one flower, got " + count);
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void lavenderIsConsolidatedAndFlowersRemainPollinatable(GameTestHelper helper) {
		var oldId = com.haugen.redux.MinecraftRedux.id("lavender_bush");
		helper.assertTrue(!net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(oldId)
				&& !net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(oldId), "The duplicate lavender must be removed from both registries");
		for (var flower : java.util.List.of(ReduxBlocks.LAVENDER.get(), ReduxBlocks.SNAPDRAGON.get())) {
			helper.assertTrue(flower.defaultBlockState().is(net.minecraft.tags.BlockTags.FLOWERS), "Bees must recognize " + flower + " as a flower");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void cattailsKeepTheirWaterWhenUpperHalfIsBroken(GameTestHelper helper) {
		var level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
		level.setBlock(pos.below(), Blocks.MUD.defaultBlockState(), 3);
		level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
		var plant = ReduxBlocks.CATTAIL.get();
		var lower = plant.defaultBlockState().setValue(com.haugen.redux.block.CattailBlock.WATERLOGGED, true);
		helper.assertTrue(lower.canSurvive(level, pos), "Cattails must grow in shallow water on mud");
		net.minecraft.world.level.block.DoublePlantBlock.placeAt(level, lower, pos, 3);
		helper.assertTrue(level.getFluidState(pos).isSource(), "Lower cattail must retain source water");
		var drops = Block.getDrops(level.getBlockState(pos.above()), level, pos.above(), null);
		helper.assertTrue(drops.size() == 1 && drops.getFirst().is(plant.asItem()), "Upper cattail must drop one plant");
		level.destroyBlock(pos.above(), false);
		helper.assertTrue(level.getBlockState(pos).is(Blocks.WATER), "Removing the top must restore the lower water block");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void woodDropsAndSignBlockEntitiesUseNewFamilies(GameTestHelper helper) {
		var level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
		level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 3);
		for (var set : java.util.List.of(ReduxBlocks.OLIVE, ReduxBlocks.CYPRESS)) {
			for (Block block : java.util.List.of(set.log, set.planks, set.sapling)) {
				var drops = Block.getDrops(block.defaultBlockState(), level, pos, null);
				helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()), block + " must use its own drops");
			}
			helper.assertTrue(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_AXE).getDestroySpeed(set.log.defaultBlockState()) > 1,
					"Axes must mine " + set.name + " logs efficiently");
			helper.assertTrue(level.getRecipeManager().byKey(com.haugen.redux.MinecraftRedux.id(set.name + "_planks")).isPresent(),
					"Wood recipes must load for " + set.name);
			level.setBlock(pos, set.sign.defaultBlockState(), 3);
			helper.assertTrue(level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.SignBlockEntity, "Custom sign must have a supported block entity");
			level.setBlock(pos, set.hangingSign.defaultBlockState(), 3);
			helper.assertTrue(level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.HangingSignBlockEntity, "Custom hanging sign must have a supported block entity");
		}
		helper.succeed();
	}
	@GameTest(template = EMPTY_STRUCTURE)
	public void warmCoatFollowsSpawnBiome(GameTestHelper helper) {
		for (var biome : java.util.List.of(ReduxBiomes.GRAPEVINE_FIELDS, ReduxBiomes.GRAPEVINE_SHRUBLANDS, Biomes.JAGGED_PEAKS)) {
			helper.setBiome(biome);
			Goat goat = helper.spawn(EntityType.GOAT, 3, 2, 3);
			goat.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(goat.blockPosition()), MobSpawnType.NATURAL, null);
			helper.assertTrue(((WarmGoat)goat).redux$isWarmGoat() == !biome.equals(Biomes.JAGGED_PEAKS), "Coat must follow spawn biome " + biome);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void warmCoatSurvivesSavingAndLegacyGoatsStayNormal(GameTestHelper helper) {
		Goat original = helper.spawn(EntityType.GOAT, 2, 2, 2);
		((WarmGoat)original).redux$setWarmGoat(true);
		CompoundTag saved = original.saveWithoutId(new CompoundTag());
		Goat restored = helper.spawn(EntityType.GOAT, 3, 2, 2);
		restored.load(saved);
		helper.assertTrue(((WarmGoat)restored).redux$isWarmGoat(), "Warm coat must survive save/load");
		saved.remove(WarmGoat.SAVE_KEY);
		restored.load(saved);
		helper.assertTrue(!((WarmGoat)restored).redux$isWarmGoat(), "Existing goats without a coat tag must remain normal");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void coatSynchronizesToClientData(GameTestHelper helper) {
		Goat server = helper.spawn(EntityType.GOAT, 2, 2, 2);
		Goat clientCopy = helper.spawn(EntityType.GOAT, 3, 2, 2);
		((WarmGoat)server).redux$setWarmGoat(true);
		clientCopy.getEntityData().assignValues(server.getEntityData().packDirty());
		helper.assertTrue(((WarmGoat)clientCopy).redux$isWarmGoat(), "Warm coat must be transmitted in synchronized entity data");
		((WarmGoat)server).redux$setWarmGoat(false);
		clientCopy.getEntityData().assignValues(server.getEntityData().packDirty());
		helper.assertTrue(!((WarmGoat)clientCopy).redux$isWarmGoat(), "Normal coat must synchronize as well");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void offspringInheritEitherParentsCoat(GameTestHelper helper) {
		Goat warm = helper.spawn(EntityType.GOAT, 2, 2, 2);
		Goat mate = helper.spawn(EntityType.GOAT, 3, 2, 2);
		((WarmGoat)warm).redux$setWarmGoat(true);
		((WarmGoat)mate).redux$setWarmGoat(true);
		helper.assertTrue(((WarmGoat)warm.getBreedOffspring(helper.getLevel(), mate)).redux$isWarmGoat(), "Two warm goats must produce warm offspring");
		((WarmGoat)warm).redux$setWarmGoat(false);
		((WarmGoat)mate).redux$setWarmGoat(false);
		helper.assertTrue(!((WarmGoat)warm.getBreedOffspring(helper.getLevel(), mate)).redux$isWarmGoat(), "Two normal goats must produce normal offspring");
		((WarmGoat)warm).redux$setWarmGoat(true);
		int warmChildren = 0;
		for (int index = 0; index < 32; index++) {
			if (((WarmGoat)warm.getBreedOffspring(helper.getLevel(), mate)).redux$isWarmGoat()) warmChildren++;
		}
		helper.assertTrue(warmChildren > 0 && warmChildren < 32, "Mixed parents must be able to produce either coat");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void lavenderSurvivesOnSoilAndDropsItself(GameTestHelper helper) {
		BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
		var level = helper.getLevel();
		var bush = ReduxBlocks.LAVENDER.get().defaultBlockState();
		level.setBlock(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
		helper.assertTrue(bush.canSurvive(level, pos), "Lavender must grow on grass blocks");
		level.setBlock(pos, bush, 3);
		var drops = Block.getDrops(bush, level, pos, null);
		helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ReduxBlocks.LAVENDER.get().asItem()), "Lavender must drop its own plant item");
		level.setBlock(pos.below(), Blocks.SAND.defaultBlockState(), 3);
		helper.assertTrue(!bush.canSurvive(level, pos), "Lavender must not grow on sand");
		helper.succeed();
	}
}
