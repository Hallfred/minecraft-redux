package com.haugen.redux.content.drop;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.entity.CreakingEntity;
import com.haugen.redux.entity.SulfurCubeEntity;
import com.haugen.redux.block.CreakingHeartBlock;
import com.haugen.redux.registry.EntityTypeRegistration;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.Heightmap;

public final class DropMobs {
    public static final EntityType<CreakingEntity> CREAKING = register("creaking",
            EntityType.Builder.of(CreakingEntity::new, MobCategory.MONSTER).sized(0.72F, 2.65F).fireImmune().clientTrackingRange(8));
    public static final EntityType<SulfurCubeEntity> SULFUR_CUBE = register("sulfur_cube",
            EntityType.Builder.of(SulfurCubeEntity::new, MobCategory.MONSTER).sized(0.65F, 0.65F).clientTrackingRange(8));
    public static final BlockEntityType<CreakingHeartBlock.Heart> HEART = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, MinecraftRedux.id("creaking_heart"),
            FabricBlockEntityTypeBuilder.create(CreakingHeartBlock.Heart::new, DropBlocks.CREAKING_HEART).build());
    public static final Item CREAKING_SPAWN_EGG = registerEgg("creaking", CREAKING, 0x776D60, 0xFF9229);
    public static final Item SULFUR_CUBE_SPAWN_EGG = registerEgg("sulfur_cube", SULFUR_CUBE, 0x8B5C17, 0xF3D453);
    public static final SulfurCubeBucketItem SULFUR_CUBE_BUCKET = Registry.register(BuiltInRegistries.ITEM,
            MinecraftRedux.id("sulfur_cube_bucket"), new SulfurCubeBucketItem(new Item.Properties().stacksTo(1)));
    public static final Item BLUE_EGG = Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id("blue_egg"),
            new EggItem(new Item.Properties().stacksTo(16)));
    public static final Item BROWN_EGG = Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id("brown_egg"),
            new EggItem(new Item.Properties().stacksTo(16)));

    private DropMobs() {
        FabricDefaultAttributeRegistry.register(CREAKING, CreakingEntity.attributes());
        FabricDefaultAttributeRegistry.register(SULFUR_CUBE, Monster.createMonsterAttributes());
        SpawnPlacements.register(SULFUR_CUBE,
                SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getDifficulty() != Difficulty.PEACEFUL
                        && Monster.isDarkEnoughToSpawn(level, pos, random)
                        && Mob.checkMobSpawnRules(type, level, reason, pos, random));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> {
            entries.accept(CREAKING_SPAWN_EGG);
            entries.accept(SULFUR_CUBE_SPAWN_EGG);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> entries.accept(SULFUR_CUBE_BUCKET));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> {
            entries.accept(BLUE_EGG);
            entries.accept(BROWN_EGG);
        });
        DispenserBlock.registerProjectileBehavior(BLUE_EGG);
        DispenserBlock.registerProjectileBehavior(BROWN_EGG);
        DispenserBlock.registerBehavior(SULFUR_CUBE_BUCKET, new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(net.minecraft.core.dispenser.BlockSource source, ItemStack stack) {
                var pos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                return SULFUR_CUBE_BUCKET.release(source.level(), pos, stack) ? new ItemStack(Items.BUCKET)
                        : super.execute(source, stack);
            }
        });
    }

    private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        var id = MinecraftRedux.id(name);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, id, EntityTypeRegistration.build(builder, id.toString()));
    }

    private static Item registerEgg(String name, EntityType<? extends net.minecraft.world.entity.Mob> type,
                                    int shell, int spots) {
        return Registry.register(BuiltInRegistries.ITEM, MinecraftRedux.id(name + "_spawn_egg"),
                new SpawnEggItem(type, shell, spots, new Item.Properties()));
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(CREAKING, CreakingEntity.attributes());
        FabricDefaultAttributeRegistry.register(SULFUR_CUBE, Monster.createMonsterAttributes());
        SpawnPlacements.register(SULFUR_CUBE,
                SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getDifficulty() != Difficulty.PEACEFUL
                        && Monster.isDarkEnoughToSpawn(level, pos, random)
                        && Mob.checkMobSpawnRules(type, level, reason, pos, random));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> {
            entries.accept(CREAKING_SPAWN_EGG);
            entries.accept(SULFUR_CUBE_SPAWN_EGG);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> entries.accept(SULFUR_CUBE_BUCKET));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> {
            entries.accept(BLUE_EGG);
            entries.accept(BROWN_EGG);
        });
        DispenserBlock.registerProjectileBehavior(BLUE_EGG);
        DispenserBlock.registerProjectileBehavior(BROWN_EGG);
        DispenserBlock.registerBehavior(SULFUR_CUBE_BUCKET, new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(net.minecraft.core.dispenser.BlockSource source, ItemStack stack) {
                var pos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                return SULFUR_CUBE_BUCKET.release(source.level(), pos, stack) ? new ItemStack(Items.BUCKET)
                        : super.execute(source, stack);
            }
        });
    }

}
