package com.haugen.redux.content.biome;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.registry.ReduxBiomes;
import com.haugen.redux.util.EntityQueries;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;


/** Local climate effects never change the world's shared rain or thunder state. */
public final class BiomeEnvironment {
    public static final Holder<MobEffect> RESTORATION = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            MinecraftRedux.id("restoration"), new MobEffect(MobEffectCategory.BENEFICIAL, 0x52D9C2) {
                @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) { return duration % 40 == 0; }
                @Override public boolean applyEffectTick(LivingEntity entity, int amplifier) {
                    if (entity.getHealth() < entity.getMaxHealth()) entity.heal(1.0F);
                    return true;
                }
            });
    public static final EntityType<Tumbleweed> TUMBLEWEED = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            MinecraftRedux.id("tumbleweed"), com.haugen.redux.registry.EntityTypeRegistration.build(
                    EntityType.Builder.of(Tumbleweed::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(3), "minecraft-redux:tumbleweed"));

    public static boolean goldenHaze(Level level, Holder<Biome> biome) {
        return biome.is(ReduxBiomes.GOLDEN_WILDS) && (level.isRaining() || Math.floorMod(level.getDayTime(), 48000) >= 30000);
    }
    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            BlockPos pos = hit.getBlockPos();
            if (player.isSpectator() || !world.getBlockState(pos).is(ThemedBlocks.PEAT_MUD) || !player.getItemInHand(hand).is(ItemTags.HOES)
                    || !world.getBlockState(pos.above()).isAir() || !player.mayUseItemAt(pos, hit.getDirection(), player.getItemInHand(hand)))
                return InteractionResult.PASS;
            if (!world.isClientSide) {
                world.setBlock(pos, ThemedBlocks.PEAT_FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7), Block.UPDATE_ALL);
                player.getItemInHand(hand).hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                world.playSound(null, pos, net.minecraft.sounds.SoundEvents.HOE_TILL, net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
            }
            return InteractionResult.sidedSuccess(world.isClientSide);
        });
        ServerTickEvents.END_WORLD_TICK.register(BiomeEnvironment::tick);
    }
    private static void tick(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) return;
        long tick = level.getGameTime();
        if (tick % 10 != 0 || level.players().isEmpty()) return;
        var visited = new IntOpenHashSet();
        for (var player : level.players()) {
            if (player.isSpectator()) continue;
            for (var entity : level.getEntitiesOfClass(Entity.class, player.getBoundingBox().inflate(12, 4, 12),
                    candidate -> candidate.isInWater() && !visited.contains(candidate.getId()))) {
                visited.add(entity.getId());
                applyWaterEffects(level, entity, tick);
            }
            if (tick % 200 != 0) continue;
            // Use already loaded chunks and bound effects per player; no chunk loads or world-wide scans.
            int dx = 16 + level.random.nextInt(24), dz = level.random.nextInt(65) - 32;
            BlockPos sample = player.blockPosition().offset(level.random.nextBoolean() ? dx : -dx, 0, dz);
            if (!level.hasChunkAt(sample)) continue;
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sample);
            Holder<Biome> biome = level.getBiome(surface);
            if (!level.canSeeSky(surface)) continue;
            if (biome.is(ReduxBiomes.SCORCHED_DUNES) && tick % 600 == 0 && level.random.nextInt(3) == 0) {
                LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(level);
                if (lightning != null) { lightning.moveTo(Vec3.atBottomCenterOf(surface)); level.addFreshEntity(lightning); }
            }
            if (goldenHaze(level, biome) && !EntityQueries.hasAtLeast(level, Tumbleweed.class, player.getBoundingBox().inflate(48), 4)) {
                Tumbleweed tumbleweed = TUMBLEWEED.create(level);
                if (tumbleweed != null) { tumbleweed.moveTo(Vec3.atBottomCenterOf(surface)); level.addFreshEntity(tumbleweed); }
            }
        }
    }
    public static void applyWaterEffects(ServerLevel level, Entity entity, long tick) {
        var below = entity.blockPosition().mutable();
        for (int depth = 0; depth <= 3; depth++) {
            below.setY(entity.blockPosition().getY() - depth);
            var state = level.getBlockState(below);
            if (state.is(ThemedBlocks.SPRING_LIMESTONE)) {
                if (tick % 20 == 0 && entity instanceof LivingEntity living) living.addEffect(new MobEffectInstance(RESTORATION, 100, 0, true, true));
                break;
            }
            if (state.is(ThemedBlocks.STEAM_VENT)) {
                ThemedBlocks.launch(entity);
                level.sendParticles(ParticleTypes.CLOUD, below.getX() + 0.5, below.getY() + 1.5, below.getZ() + 0.5, 5, 0.3, 0.3, 0.3, 0.03);
                break;
            }
        }
    }
    public static void lightningStrike(ServerLevel level, BlockPos at) {
        if (!level.getBiome(at).is(ReduxBiomes.SCORCHED_DUNES)) return;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-1, -2, -1), at.offset(1, 0, 1))) {
            if (level.getBlockState(pos).is(Blocks.RED_SAND) || level.getBlockState(pos).is(Blocks.SAND))
                level.setBlock(pos, ThemedBlocks.FULGURITE.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    /** Item rendering supplies a temporary dead-bush appearance; this is a bounded, moving entity. */
    public static class Tumbleweed extends ItemEntity {
        public Tumbleweed(EntityType<? extends ItemEntity> type, Level level) {
            super(type, level);
            setItem(new ItemStack(Items.DEAD_BUSH));
            getItem().set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.translatable("entity.minecraft-redux.tumbleweed"));
            setNeverPickUp();
        }
        @Override public void tick() {
            super.tick();
            if (!level().isClientSide) {
                if (tickCount > 1200 || isInWater()) { discard(); return; }
                double wind = 0.10 + 0.04 * Math.sin((level().getGameTime() + getId()) * 0.02);
                setDeltaMovement(wind, onGround() ? 0.19 : getDeltaMovement().y, wind * 0.55);
                hasImpulse = true;
            }
        }
    }
    private BiomeEnvironment() {}
}
