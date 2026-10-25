package com.haugen.redux.content.removal;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.level.storage.loot.LootTable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Additional Redux entrypoint: keeps existing mob/tree initialization intact.
 */
public final class ReduxContentPurge implements ModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("minecraft-redux/content-removal");

    @Override
    public void onInitialize() {
        ReduxContentRemovalPolicy policy = ReduxContentRemovalPolicy.INSTANCE;
        BiomeModifications.create(ResourceLocation.fromNamespaceAndPath("minecraft-redux", "remove_content"))
                .add(ModificationPhase.REMOVALS, context -> true, context ->
                        context.getSpawnSettings().removeSpawns((category, spawn) -> policy.removesEntity(spawn.type)));

        ItemGroupEvents.MODIFY_ENTRIES_ALL.register((group, entries) -> {
            entries.getDisplayStacks().removeIf(policy::removesItem);
            entries.getSearchTabStacks().removeIf(policy::removesItem);
        });

        // Also enforce explicit/derived empty loot tables after datapack changes.
        var removedLoot = policy.effectiveLootTables();
        LootTableEvents.REPLACE.register((key, table, source, registries) ->
                removedLoot.contains(key.location()) ? LootTable.EMPTY : null);

        UseItemCallback.EVENT.register((player, level, hand) ->
                policy.removesItem(player.getItemInHand(hand))
                        ? InteractionResultHolder.fail(player.getItemInHand(hand))
                        : InteractionResultHolder.pass(player.getItemInHand(hand)));
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                policy.removesItem(player.getItemInHand(hand)) || policy.removesBlock(level.getBlockState(hit.getBlockPos()).getBlock())
                        ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                policy.removesItem(player.getItemInHand(hand)) ? InteractionResult.FAIL : InteractionResult.PASS);

        // Validate after all mod initializers have registered their content.
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            policy.entities().stream().filter(id -> !BuiltInRegistries.ENTITY_TYPE.containsKey(id))
                    .forEach(id -> LOGGER.warn("Unknown removed entity ID: {}", id));
            policy.items().stream().filter(id -> !BuiltInRegistries.ITEM.containsKey(id))
                    .forEach(id -> LOGGER.warn("Unknown removed item ID: {}", id));
            policy.blocks().stream().filter(id -> !BuiltInRegistries.BLOCK.containsKey(id))
                    .forEach(id -> LOGGER.warn("Unknown removed block ID: {}", id));
            LOGGER.info("Content removal: {} entity types, {} effective items, {} blocks, {} explicit recipes",
                    policy.entities().size(), policy.effectiveItems().size(), policy.blocks().size(), policy.recipes().size());
        });
    }
}
