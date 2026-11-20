package com.haugen.redux;

import com.haugen.redux.block.CreakingHeartBlock;
import com.haugen.redux.block.PaleMossCarpetBlock;
import com.haugen.redux.block.ShelfMushroomBlock;
import com.haugen.redux.block.SulfurSpikeBlock;
import com.haugen.redux.content.biome.ThemedBlocks;
import com.haugen.redux.content.drop.DropBlocks;
import com.haugen.redux.content.drop.DropMobs;
import com.haugen.redux.content.drop.FarmAnimalVariant;
import com.haugen.redux.content.wood.WoodContent;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class DropIntegrationGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    @SuppressWarnings("removal")
    public void strawBedSleepsOnceWithoutChangingRespawn(GameTestHelper helper) {
        var level = helper.getLevel();
        var foot = helper.absolutePos(new BlockPos(3, 2, 2));
        var head = foot.south();
        var respawn = foot.west();
        var bed = DropBlocks.STRAW_BED;
        level.setBlockAndUpdate(foot.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(head.below(), Blocks.STONE.defaultBlockState());
        var player = helper.makeMockServerPlayerInLevel();
        long originalTime = level.getDayTime();
        try {
            player.setPos(foot.getX() + 0.5, foot.getY(), foot.getZ() - 0.5);
            player.setYRot(0);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(bed));
            var hit = new BlockHitResult(Vec3.atCenterOf(foot.below()), Direction.UP, foot.below(), false);
            helper.assertTrue(player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit))
                    .consumesAction(), "The straw bed item must place both halves");
            var headState = level.getBlockState(head);
            helper.assertTrue(headState.is(bed) && headState.getValue(BedBlock.PART) == BedPart.HEAD
                            && level.getBlockState(foot).getValue(BedBlock.PART) == BedPart.FOOT,
                    "Straw bed halves must face south and connect");
            helper.assertTrue(headState.getShape(level, head).max(Direction.Axis.Y) == 5.0 / 16.0,
                    "The head half must include the raised pillow");
            player.setRespawnPosition(level.dimension(), respawn, 0, true, false);
            level.setDayTime(18000);
            level.updateSkyBrightness();
            var sleep = player.startSleepInBed(head);
            helper.assertTrue(sleep.right().isPresent(), "Straw beds must allow sleep: " + sleep);
            helper.assertTrue(respawn.equals(player.getRespawnPosition()), "Sleeping must preserve the old respawn point");
            player.stopSleepInBed(true, true);
            helper.assertTrue(level.isEmptyBlock(head) && level.isEmptyBlock(foot), "Waking must consume both halves");
            helper.succeed();
        } finally {
            level.setDayTime(originalTime);
            level.updateSkyBrightness();
            level.getServer().getPlayerList().remove(player);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void paleMossGrowthUpdatesTipAndCarpetDrops(GameTestHelper helper) {
        var level = helper.getLevel();
        var start = helper.absolutePos(new BlockPos(2, 4, 2));
        var moss = DropBlocks.PALE_HANGING_MOSS;
        level.setBlockAndUpdate(start.above(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(start, moss.defaultBlockState());
        var growth = (BonemealableBlock) moss;
        growth.performBonemeal(level, level.random, start, level.getBlockState(start));
        var tip = level.getBlockState(start.below());
        helper.assertTrue(tip.is(moss) && tip.getValue(DropBlocks.HANGING_MOSS_TIP)
                        && !level.getBlockState(start).getValue(DropBlocks.HANGING_MOSS_TIP),
                "Bonemeal must move the tip to the new lowest segment");
        level.removeBlock(start.below(), false);
        helper.assertTrue(level.getBlockState(start).getValue(DropBlocks.HANGING_MOSS_TIP),
                "Removing the tip must update the segment above");
        level.removeBlock(start.above(), false);
        helper.assertTrue(level.isEmptyBlock(start), "Hanging moss must break without ceiling support");

        var carpet = DropBlocks.PALE_MOSS_CARPET.defaultBlockState();
        helper.assertTrue(Block.getDrops(carpet, level, start, null, null, ItemStack.EMPTY).size() == 1
                        && Block.getDrops(carpet.setValue(PaleMossCarpetBlock.BASE, false),
                        level, start, null, null, ItemStack.EMPTY).isEmpty(),
                "Only the carpet base must drop an item");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void heartPowersOnlyBetweenAlignedPaleOakLogs(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var log = WoodContent.PALE_OAK.log().defaultBlockState();
        level.setBlockAndUpdate(pos.below(), log);
        level.setBlockAndUpdate(pos.above(), log);
        level.setBlockAndUpdate(pos, DropBlocks.CREAKING_HEART.defaultBlockState());
        helper.runAfterDelay(24, () -> {
            helper.assertTrue(level.getBlockState(pos).getValue(CreakingHeartBlock.ACTIVE),
                    "Aligned pale oak logs must activate the heart");
            level.setBlockAndUpdate(pos.above(), Blocks.OAK_LOG.defaultBlockState());
        });
        helper.runAfterDelay(48, () -> {
            helper.assertFalse(level.getBlockState(pos).getValue(CreakingHeartBlock.ACTIVE),
                    "Ordinary oak logs must not activate the heart");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sulfurCubeAbsorptionAndBucketPreserveTheBlock(GameTestHelper helper) {
        var level = helper.getLevel();
        var cube = helper.spawn(DropMobs.SULFUR_CUBE, new BlockPos(2, 2, 2));
        cube.setSize(2, true);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BLUE_ICE, 2));
        cube.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(cube.absorbed().is(Items.BLUE_ICE) && cube.isNoAi()
                        && player.getMainHandItem().getCount() == 1, "Feeding the cube must consume one block");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        cube.interact(player, InteractionHand.MAIN_HAND);
        var bucket = player.getMainHandItem();
        helper.assertTrue(bucket.is(DropMobs.SULFUR_CUBE_BUCKET) && bucket.has(DataComponents.BUCKET_ENTITY_DATA)
                && cube.isRemoved(), "Capturing the cube must preserve its data and remove the original");

        var support = helper.absolutePos(new BlockPos(2, 1, 2));
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        var hit = new BlockHitResult(Vec3.atCenterOf(support), Direction.UP, support, false);
        var result = bucket.useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(result.consumesAction(), "The filled bucket must release onto an open surface");
        var released = level.getEntities(DropMobs.SULFUR_CUBE, new net.minecraft.world.phys.AABB(support).inflate(2),
                mob -> mob.isAlive()).getFirst();
        helper.assertTrue(released.absorbed().is(Items.BLUE_ICE) && released.isNoAi()
                        && player.getMainHandItem().is(Items.BUCKET),
                "The released cube must keep its block and return an empty bucket");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sulfurSpikesStackInBothDirections(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var spike = DropBlocks.SULFUR_SPIKE;
        for (Direction direction : List.of(Direction.UP, Direction.DOWN)) {
            BlockPos support = helper.absolutePos(direction == Direction.UP ? new BlockPos(2, 2, 2) : new BlockPos(4, 6, 2));
            level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
            player.setXRot(direction == Direction.UP ? 90 : -90);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(spike, 4));
            int length = 4;
            for (int step = 0; step < length; step++) {
                BlockPos clicked = support.relative(direction, step);
                var hit = new BlockHitResult(Vec3.atCenterOf(clicked), direction, clicked, false);
                helper.assertTrue(player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit))
                        .consumesAction(), "Sulfur spike placement failed facing " + direction + " at segment " + step);
            }
            var expected = List.of(DripstoneThickness.BASE, DripstoneThickness.MIDDLE,
                    DripstoneThickness.FRUSTUM, DripstoneThickness.TIP);
            for (int segment = 0; segment < length; segment++) {
                var state = level.getBlockState(support.relative(direction, segment + 1));
                helper.assertTrue(state.is(spike) && state.getValue(SulfurSpikeBlock.DIRECTION) == direction
                                && state.getValue(SulfurSpikeBlock.THICKNESS) == expected.get(segment),
                        "Wrong sulfur spike shape facing " + direction + " at segment " + segment);
            }
            level.removeBlock(support, false);
            helper.runAfterDelay(10, () -> {
                for (int segment = 1; segment <= length; segment++) {
                    helper.assertFalse(level.getBlockState(support.relative(direction, segment)).is(spike),
                            "An unsupported sulfur spike remained attached");
                }
            });
        }
        helper.runAfterDelay(11, helper::succeed);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sulfurCubesRejectHandFedAndDroppedFoliage(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos relative = new BlockPos(2, 2, 2);
        var cube = helper.spawn(DropMobs.SULFUR_CUBE, relative);
        cube.setNoGravity(true);
        cube.setNoAi(true);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (var item : List.of(Items.OAK_LEAVES, Items.FERN, Items.STONE_SLAB, DropBlocks.FIREFLY_BUSH.asItem())) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            cube.interact(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(cube.absorbed().isEmpty() && player.getMainHandItem().is(item),
                    "Sulfur cube consumed a non-solid block");
        }
        var leaves = new ItemEntity(level, cube.getX(), cube.getY(), cube.getZ(), new ItemStack(Items.OAK_LEAVES), 0, 0, 0);
        leaves.setNoGravity(true);
        level.addFreshEntity(leaves);
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(cube.absorbed().isEmpty() && leaves.isAlive(), "Sulfur cube picked up dropped leaves");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS));
            cube.interact(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(cube.absorbed().is(Items.GLASS), "Sulfur cube must accept transparent full blocks");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 380)
    public void geysersLiftFromTheirWaterColumnAndWetSulfurEmitsGas(GameTestHelper helper) {
        var lava = geyserColumn(helper, new BlockPos(2, 2, 2), DropBlocks.POTENT_SULFUR, Blocks.LAVA);
        var magma = geyserColumn(helper, new BlockPos(5, 2, 2), DropBlocks.POTENT_SULFUR, Blocks.MAGMA_BLOCK);
        var wet = geyserColumn(helper, new BlockPos(2, 2, 5), DropBlocks.POTENT_SULFUR, Blocks.STONE);
        var steam = geyserColumn(helper, new BlockPos(5, 2, 5), ThemedBlocks.STEAM_VENT, Blocks.STONE);
        var gasWitness = helper.spawn(EntityType.PIG, Vec3.atBottomCenterOf(wet.above()).add(0, 0.5, 0));
        gasWitness.setNoAi(true);
        gasWitness.setNoGravity(true);
        var continuousWitness = geyserWitness(helper, lava);
        var periodicWitness = geyserWitness(helper, magma);
        var steamWitness = geyserWitness(helper, steam);
        double launchY = continuousWitness.getY() + 1.0;
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(gasWitness.hasEffect(MobEffects.CONFUSION), "Wet sulfur must emit noxious gas");
            helper.assertTrue(continuousWitness.getY() > launchY, "Lava must sustain a sulfur geyser");
            helper.assertTrue(steamWitness.getY() > launchY, "A submerged steam vent must lift entities without a nearby player");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getTick() > 12, "Wait for the continuous vents and gas checks");
            helper.assertTrue(periodicWitness.getY() > launchY, "Magma must trigger a periodic sulfur geyser");
        });
    }

    private static BlockPos geyserColumn(GameTestHelper helper, BlockPos pos, Block vent, Block support) {
        helper.setBlock(pos.below(), support);
        helper.setBlock(pos, vent);
        for (Direction side : Direction.Plane.HORIZONTAL) helper.setBlock(pos.above().relative(side), Blocks.GLASS);
        helper.setBlock(pos.above(), Blocks.WATER);
        return pos;
    }

    private static ItemEntity geyserWitness(GameTestHelper helper, BlockPos vent) {
        var level = helper.getLevel();
        Vec3 center = Vec3.atBottomCenterOf(helper.absolutePos(vent.above())).add(0, 0.25, 0);
        var item = new ItemEntity(level, center.x, center.y, center.z, new ItemStack(Items.STONE), 0, 0, 0);
        item.setNoGravity(true);
        level.addFreshEntity(item);
        return item;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void shelfMushroomGrowsAfterBonemeal(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var mushroom = (ShelfMushroomBlock) DropBlocks.SHELF_MUSHROOM;
        var state = mushroom.defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        helper.assertTrue(mushroom.isValidBonemealTarget(level, pos, state),
                "Young shelf mushrooms must be valid bonemeal targets");
        mushroom.performBonemeal(level, level.getRandom(), pos, state);
        var mature = level.getBlockState(pos);
        helper.assertTrue(mature.getValue(ShelfMushroomBlock.STAGE) == 1,
                "Bonemeal must grow the shelf mushroom to its mature stage");
        var drops = Block.getDrops(mature, level, pos, null, null, ItemStack.EMPTY);
        int mushrooms = drops.stream().filter(stack -> stack.is(DropBlocks.SHELF_MUSHROOM.asItem()))
                .mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(mushrooms == 2, "Mature shelf mushrooms must drop two items");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void farmVariantsPersistAndColoredEggsCraft(GameTestHelper helper) {
        var level = helper.getLevel();
        var chicken = EntityType.CHICKEN.create(level);
        FarmAnimalVariant.set(chicken, FarmAnimalVariant.COLD);
        var tag = new CompoundTag();
        chicken.addAdditionalSaveData(tag);
        var loaded = EntityType.CHICKEN.create(level);
        loaded.readAdditionalSaveData(tag);
        helper.assertTrue(FarmAnimalVariant.of(loaded) == FarmAnimalVariant.COLD
                        && FarmAnimalVariant.of(loaded).egg() == DropMobs.BLUE_EGG,
                "Saved cold chickens must keep their variant and egg type");
        for (var egg : List.of(Items.EGG, DropMobs.BLUE_EGG, DropMobs.BROWN_EGG)) {
            var input = CraftingInput.of(3, 1, List.of(new ItemStack(Items.PUMPKIN), new ItemStack(Items.SUGAR),
                    new ItemStack(egg)));
            var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
            helper.assertTrue(recipe.isPresent() && recipe.get().value().assemble(input, level.registryAccess()).is(Items.PUMPKIN_PIE),
                    "Pumpkin pie must accept each chicken egg");
        }
        helper.succeed();
    }
}
