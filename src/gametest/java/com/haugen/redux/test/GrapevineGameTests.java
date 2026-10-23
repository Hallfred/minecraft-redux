package com.haugen.redux.test;

import com.haugen.redux.block.ReduxBlocks;
import com.haugen.redux.entity.WarmGoat;
import com.haugen.redux.worldgen.ReduxBiomes;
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
		var bush = ReduxBlocks.LAVENDER_BUSH.defaultBlockState();
		level.setBlock(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
		helper.assertTrue(bush.canSurvive(level, pos), "Lavender must grow on grass blocks");
		level.setBlock(pos, bush, 3);
		var drops = Block.getDrops(bush, level, pos, null);
		helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ReduxBlocks.LAVENDER_BUSH.asItem()), "Lavender must drop its own plant item");
		level.setBlock(pos.below(), Blocks.SAND.defaultBlockState(), 3);
		helper.assertTrue(!bush.canSurvive(level, pos), "Lavender must not grow on sand");
		helper.succeed();
	}
}
