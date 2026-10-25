package com.haugen.redux;

import com.haugen.redux.content.ocean.NautilusContent;
import com.haugen.redux.entity.nautilus.Nautilus;
import com.haugen.redux.registry.ReduxEntities;
import com.haugen.redux.screen.NautilusInventoryMenu;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.UUID;

public class NautilusGameTests implements FabricGameTest {
    private Nautilus spawn(GameTestHelper helper) {
        for (int x = 0; x < 5; x++)
            for (int y = 1; y < 5; y++)
                for (int z = 0; z < 5; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
        Nautilus mob = helper.spawn(ReduxEntities.NAUTILUS, new BlockPos(2, 2, 2));
        mob.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null);
        return mob;
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 80)
    public void swimsAndSurvivesUnderwater(GameTestHelper helper) {
        Nautilus mob = spawn(helper);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(mob.isAlive() && mob.getHealth() == mob.getMaxHealth(), "Nautilus must survive submerged AI ticks");
            helper.assertTrue(mob.getAirSupply() == 300, "Nautilus must breathe underwater");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void savesOwnerSaddleAndArmor(GameTestHelper helper) {
        Nautilus mob = spawn(helper);
        UUID owner = UUID.randomUUID();
        mob.setOwnerUUID(owner);
        mob.setTame(true, true);
        mob.equipSaddle(new ItemStack(Items.SADDLE), null);
        mob.setItemSlot(EquipmentSlot.BODY, new ItemStack(NautilusContent.DIAMOND_ARMOR));
        CompoundTag saved = new CompoundTag();
        mob.saveWithoutId(saved);
        Nautilus restored = ReduxEntities.NAUTILUS.create(helper.getLevel());
        assert restored != null;
        restored.load(saved);
        helper.assertTrue(restored.isTame() && owner.equals(restored.getOwnerUUID()), "Owner and taming must survive loading");
        helper.assertTrue(restored.isSaddled(), "Saddle must survive loading");
        helper.assertTrue(restored.getBodyArmorItem().is(NautilusContent.DIAMOND_ARMOR), "Armor must survive loading");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void inventoryShiftClickAndBreeding(GameTestHelper helper) {
        Nautilus mob = spawn(helper);
        Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        mob.tame(player);
        player.getInventory().setItem(9, new ItemStack(Items.SADDLE));
        player.getInventory().setItem(10, new ItemStack(NautilusContent.IRON_ARMOR));
        // Slot 2 is the first player slot, immediately after saddle and body armor.
        NautilusInventoryMenu menu = mob.createInventoryMenu(1, player.getInventory());
        menu.quickMoveStack(player, 2);
        helper.assertTrue(menu.getSlot(0).getItem().is(Items.SADDLE), "Shift-click must equip the saddle");
        helper.assertTrue(mob.isSaddled(), "Inventory saddle changes must synchronize to the mob");
        menu.quickMoveStack(player, 3);
        helper.assertTrue(mob.getBodyArmorItem().is(NautilusContent.IRON_ARMOR), "Shift-click must equip armor");
        menu.quickMoveStack(player, 1);
        helper.assertTrue(mob.getBodyArmorItem().isEmpty(), "Shift-click must remove armor");
        Nautilus baby = (Nautilus) mob.getBreedOffspring(helper.getLevel(), mob);
        helper.assertTrue(baby != null && baby.isTame() && player.getUUID().equals(baby.getOwnerUUID()), "Offspring must inherit taming and owner");
        assert baby != null;
        baby.setBaby(true);
        helper.assertTrue(Math.abs(baby.getBbWidth() - mob.getBbWidth() * 0.5F) < 0.001F, "Baby hitbox must match its half-size model");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void riderReceivesBreathingEffect(GameTestHelper helper) {
        Nautilus mob = spawn(helper);
        Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        mob.tame(player);
        mob.equipSaddle(new ItemStack(Items.SADDLE), null);
        helper.assertTrue(player.startRiding(mob), "Player must be able to ride a Nautilus");
        mob.tick();
        helper.assertTrue(player.hasEffect(NautilusContent.BREATH_OF_THE_NAUTILUS), "Rider must receive Breath of the Nautilus");
        helper.assertTrue(net.minecraft.world.effect.MobEffectUtil.hasWaterBreathing(player), "Breath of the Nautilus must prevent drowning");
        helper.assertTrue(!mob.dismountsUnderwater(), "Nautilus must keep its rider underwater");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void bucketFeedingReturnsWaterBucket(GameTestHelper helper) {
        Nautilus mob = spawn(helper);
        Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        mob.tame(player);
        mob.setHealth(5.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COD_BUCKET));
        mob.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Items.WATER_BUCKET), "Fish bucket feeding must return water bucket");
        helper.assertTrue(mob.getHealth() > 5.0F, "Fish bucket feeding must heal");
        helper.succeed();
    }
}
