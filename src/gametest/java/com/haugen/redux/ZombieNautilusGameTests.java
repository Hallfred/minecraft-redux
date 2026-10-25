package com.haugen.redux;

import com.haugen.redux.content.ocean.NautilusContent;
import com.haugen.redux.content.ocean.ZombieNautilusSpawning;
import com.haugen.redux.entity.nautilus.ZombieNautilus;
import com.haugen.redux.registry.ReduxEntities;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;

public class ZombieNautilusGameTests implements FabricGameTest {
    /**
     * Fill neighboring biome cells as well, including terrain reused by earlier batches.
     */
    private static void setTestBiome(GameTestHelper helper, ResourceKey<Biome> biome) {
        var bounds = helper.getBounds().inflate(8);
        var result = FillBiomeCommand.fill(helper.getLevel(),
                BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ),
                BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ),
                helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(biome));
        helper.assertTrue(result.left().isPresent(), "Test biome fixture must be filled successfully");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "warm_ocean")
    public void warmVariantAndEquipmentSurviveLoading(GameTestHelper helper) {
        setTestBiome(helper, Biomes.WARM_OCEAN);
        ZombieNautilus mob = helper.spawn(ReduxEntities.ZOMBIE_NAUTILUS, new BlockPos(2, 1, 2));
        mob.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null);
        helper.assertTrue(mob.isCoralVariant(), "Warm oceans must select the coral variant");
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        mob.tame(player);
        mob.equipSaddle(new ItemStack(Items.SADDLE), null);
        mob.setBodyArmorItem(new ItemStack(NautilusContent.DIAMOND_ARMOR));
        CompoundTag saved = new CompoundTag();
        mob.saveWithoutId(saved);
        ZombieNautilus restored = ReduxEntities.ZOMBIE_NAUTILUS.create(helper.getLevel());
        restored.load(saved);
        helper.assertTrue(restored.isCoralVariant(), "Coral variant must survive loading");
        helper.assertTrue(player.getUUID().equals(restored.getOwnerUUID()) && restored.isTame(), "Taming and ownership must survive loading");
        helper.assertTrue(restored.isSaddled() && restored.getBodyArmorItem().is(NautilusContent.DIAMOND_ARMOR), "Equipment must survive loading");
        saved.putString("variant", "unknown:variant");
        restored.load(saved);
        helper.assertTrue(!restored.isCoralVariant(), "Unknown variants must fall back to temperate");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 80, batch = "temperate_ocean")
    public void temperateZombieSurvivesOnLandWithoutBreeding(GameTestHelper helper) {
        setTestBiome(helper, Biomes.OCEAN);
        helper.setBlock(new BlockPos(2, 4, 2), Blocks.STONE);
        ZombieNautilus mob = helper.spawn(ReduxEntities.ZOMBIE_NAUTILUS, new BlockPos(2, 1, 2));
        // Keep the mob under the roof: sunlight damage is independent of drying out.
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null);
        mob.setAirSupply(0);
        mob.setBaby(true);
        helper.assertTrue(!mob.isCoralVariant(), "Other oceans must select temperate");
        helper.assertTrue(!mob.isBaby() && !mob.canFallInLove(), "Zombie Nautilus must remain adult and unable to breed");
        helper.assertTrue(mob.getBreedOffspring(helper.getLevel(), mob) == null, "Zombie Nautilus must not produce offspring");
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(mob.isAlive() && mob.getHealth() == mob.getMaxHealth(),
                    "Zombie Nautilus must not dry out on land: health=" + mob.getHealth()
                            + ", air=" + mob.getAirSupply() + ", damage=" + mob.getLastDamageSource());
            helper.assertTrue(mob.getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD), "Zombie Nautilus must be classified as undead");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "temperate_ocean")
    public void drownedMountSpawningRespectsSpawnReason(GameTestHelper helper) {
        setTestBiome(helper, Biomes.OCEAN);
        Drowned drowned = helper.spawn(EntityType.DROWNED, new BlockPos(2, 1, 2));
        drowned.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
        var level = helper.getLevel();
        var difficulty = level.getCurrentDifficultyAt(drowned.blockPosition());
        ZombieNautilusSpawning.trySpawnMount(drowned, level, difficulty, MobSpawnType.COMMAND);
        helper.assertTrue(!drowned.isPassenger(), "Command-spawned Drowned must not generate mounts");
        // Select a successful roll without relying on a probabilistic test.
        long seed = 0;
        do {
            level.getRandom().setSeed(seed++);
        } while (level.getRandom().nextFloat() >= 0.5F);
        level.getRandom().setSeed(seed - 1);
        ZombieNautilusSpawning.trySpawnMount(drowned, level, difficulty, MobSpawnType.NATURAL);
        helper.assertTrue(drowned.getVehicle() instanceof ZombieNautilus, "Qualifying natural Drowned must spawn riding a Zombie Nautilus");
        ZombieNautilus mount = (ZombieNautilus) drowned.getVehicle();
        helper.assertTrue(!mount.canBeLeashed(), "A mount occupied by a mob cannot be leashed");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void tamedZombieSupportsRiderAndInventory(GameTestHelper helper) {
        ZombieNautilus mob = helper.spawn(ReduxEntities.ZOMBIE_NAUTILUS, new BlockPos(2, 1, 2));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        mob.tame(player);
        player.getInventory().setItem(9, new ItemStack(Items.SADDLE));
        player.getInventory().setItem(10, new ItemStack(NautilusContent.IRON_ARMOR));
        var menu = mob.createInventoryMenu(1, player.getInventory());
        menu.quickMoveStack(player, 2);
        menu.quickMoveStack(player, 3);
        helper.assertTrue(mob.isSaddled() && mob.isWearingBodyArmor(), "Zombie Nautilus inventory must equip saddle and armor");
        helper.assertTrue(player.startRiding(mob), "Tamed Zombie Nautilus must accept a rider");
        mob.tick();
        helper.assertTrue(mob.getControllingPassenger() == player, "Saddled rider must control the mount");
        helper.assertTrue(player.hasEffect(NautilusContent.BREATH_OF_THE_NAUTILUS), "Zombie Nautilus must protect its rider's breathing");
        helper.succeed();
    }
}
