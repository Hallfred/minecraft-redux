package com.haugen.redux.worldgen;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** Namespaced overrides for imported structures; generic vanilla types retain their usual setting. */
public final class StructureProfiles {
    private static final Map<ResourceLocation, StructureTerrain.Site> PROFILES = profiles();

    private static Map<ResourceLocation, StructureTerrain.Site> profiles() {
        var entries = new HashMap<ResourceLocation, StructureTerrain.Site>();
        add(entries, StructureTerrain.Site.FLOATING, "minecraft-redux", "end_castle", "end_ship");
        add(entries, StructureTerrain.Site.ISLAND, "minecraft-redux", "end_lighthouse");
        add(entries, StructureTerrain.Site.NETHER_GROUND, "minecraft-redux", "hamlet", "piglin_camp");
        add(entries, StructureTerrain.Site.NETHER_GROUND, "minecraft-redux", "nether/crimson_enchanting_table",
                "nether/nether_pillar", "nether/overworld_leak_1", "nether/overworld_leak_2");
        add(entries, StructureTerrain.Site.SPAN, "minecraft-redux", "piglin_donjon", "citadel");
        add(entries, StructureTerrain.Site.SPAN, "minecraft", "fortress", "ruined_portal_nether");
        add(entries, StructureTerrain.Site.CAVE, "minecraft-redux", "underground/sunken_tower",
                "underground/old_refinery", "underground/oak_cabin", "underground/mining_outpost",
                "underground/giant_bee_hive", "underground/frosted_dungeon");
        add(entries, StructureTerrain.Site.WETLAND, "minecraft-redux", "witch_hut", "pillager/beach_pillager_camp",
                "pillager/swamp_pillager_tower", "ruins/small_swamp_ruins");
        add(entries, StructureTerrain.Site.SEABED, "minecraft", "ruined_portal_ocean");
        add(entries, StructureTerrain.Site.BURIED, "minecraft", "ancient_city", "fossil", "trail_ruins", "trial_chambers");
        for (String namespace : new String[]{"minecraft", "minecraft-redux"}) {
            add(entries, StructureTerrain.Site.VILLAGE, namespace,
                    "village_plains", "village_desert", "village_savanna", "village_snowy", "village_taiga");
        }
        return Map.copyOf(entries);
    }

    private static void add(Map<ResourceLocation, StructureTerrain.Site> entries, StructureTerrain.Site profile,
                            String namespace, String... paths) {
        for (String path : paths) {
            var id = ResourceLocation.fromNamespaceAndPath(namespace, path);
            if (entries.putIfAbsent(id, profile) != null) throw new IllegalStateException("Duplicate structure profile: " + id);
        }
    }

    public static StructureTerrain.Site site(ResourceLocation id, Structure structure) {
        var explicit = id == null ? null : PROFILES.get(id);
        if (explicit != null) return explicit;
        if (structure.type() == StructureType.END_CITY) return StructureTerrain.Site.ISLAND;
        if (structure.type() == StructureType.SWAMP_HUT) return StructureTerrain.Site.WETLAND;
        if (structure instanceof net.minecraft.world.level.levelgen.structure.structures.ShipwreckStructure wreck && wreck.isBeached)
            return StructureTerrain.Site.LAND;
        if (structure.type() == StructureType.OCEAN_RUIN || structure.type() == StructureType.OCEAN_MONUMENT
                || structure.type() == StructureType.SHIPWRECK) return StructureTerrain.Site.SEABED;
        if (structure.type() == StructureType.STRONGHOLD || structure.type() == StructureType.MINESHAFT
                || structure.type() == StructureType.BURIED_TREASURE || structure.type() == StructureType.NETHER_FOSSIL)
            return StructureTerrain.Site.BURIED;
        return StructureTerrain.Site.LAND;
    }

    private StructureProfiles() {}
}
