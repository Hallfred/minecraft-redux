// Adapted from VanillaBackport's LootIntegrations. See THIRD_PARTY_NOTICES.md.
package com.haugen.redux.nautilus;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import java.util.Set;

public final class NautilusLoot {
    private NautilusLoot() {}

    public static void register() {
        var tables = Set.of(BuiltInLootTables.BURIED_TREASURE, BuiltInLootTables.UNDERWATER_RUIN_BIG,
                BuiltInLootTables.UNDERWATER_RUIN_SMALL, BuiltInLootTables.SHIPWRECK_SUPPLY,
                BuiltInLootTables.SHIPWRECK_MAP, BuiltInLootTables.SHIPWRECK_TREASURE);
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            if (source.isBuiltin() && tables.contains(key)) {
                table.pool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                        .add(EmptyLootItem.emptyItem().setWeight(148))
                        .add(LootItem.lootTableItem(NautilusContent.COPPER_ARMOR).setWeight(20))
                        .add(LootItem.lootTableItem(NautilusContent.IRON_ARMOR).setWeight(10))
                        .add(LootItem.lootTableItem(NautilusContent.GOLDEN_ARMOR).setWeight(5))
                        .add(LootItem.lootTableItem(NautilusContent.DIAMOND_ARMOR).setWeight(2)).build());
            }
        });
    }
}
