# Reusable biome features

## Inventory

The former combined system had 31 configured/placed feature pairs:

- `grapevine_fields_vegetation`, combining waterside trees, sandy clearings, boulders, cacti, lavender, shrubs, and golden grass.
- `theme_<biome>_terrain` and `theme_<biome>_vegetation` for each of the 14 biomes in the table below (28 pairs).
- `theme_cypress_fields_pools` and `theme_tropical_basin_pools` (two pairs).

The themed Grapevine vegetation resource was unused by its biome; the separate Grapevine vegetation pass supplied its plants. Both old resources have been replaced.

Existing JSON tree selectors, random patches, disks, deltas, and stone pillars already describe individual features. They remain reusable as authored; mixed species selectors and material palettes are intentional variations of one feature.

## Categories

| Category | Contents | Generation step |
| --- | --- | --- |
| Landforms | Terraces, lowlands, wetland channels, marble cliffs and grottos, basins, gentle hills | RAW_GENERATION (0) |
| Surface materials | Grass/soil patches, mud, peat, sand, pale clay/terracotta, ice/scree, snow, cliff soil, floodwater | RAW_GENERATION (0), after the associated landform |
| Pools | Supported limestone, geothermal, and broad clay spring basins | LAKES (1) |
| Trees and shrubs | Waterside woodland, tall spruce, ancient oaks, charred/petrified trunks, shrub swaths | VEGETAL_DECORATION (9) |
| Flowers and grasses | Lavender, grotto flowers, alliums, azure bluets, cornflowers, dandelions, grasses, ferns, dead bushes | VEGETAL_DECORATION (9) |
| Ground and canopy details | Clearing boulders/cacti, luminous moss, ash, mushrooms, vines, lily pads, flooded bamboo, exposed fossils | VEGETAL_DECORATION (9) |

The initial split produced 62 configured/placed pairs. After consolidation, its distinct behaviors use 41 custom configured features and 42 placed features, plus existing Redux and vanilla patches. Replacement IDs below include their namespaces. Terrain and vegetation variants with different density or depth settings share component implementations.

## Replacement table

Each row expands the former `theme_<biome>_terrain` and `theme_<biome>_vegetation` pair. Lists describe the components; use the order in the authored biome JSON when composing them.

| Former biome theme | Terrain components | Vegetation components |
| --- | --- | --- |
| `grapevine_fields` | `minecraft-redux:terrain/terraces`, `minecraft-redux:terrain/terrace_grass` | `minecraft:flower_default`, `minecraft:patch_tall_grass`, `minecraft:patch_grass_normal` |
| `alpine_massif` | `minecraft-redux:terrain/ice_scree`, `minecraft-redux:terrain/snow_drifts` | `minecraft-redux:vegetation/alpine_spruce` |
| `cypress_fields` | `minecraft-redux:terrain/rolling_lowlands`, `minecraft-redux:terrain/lowland_soil` | `minecraft:flower_default`, `minecraft:patch_tall_grass`, `minecraft:patch_grass_normal` |
| `marsh` | `minecraft-redux:terrain/wetland_channels`, `minecraft-redux:terrain/wetland_mud`, `minecraft-redux:terrain/floodwater` | `minecraft:patch_waterlily`, `minecraft:patch_grass_taiga_2`, `minecraft:patch_grass_normal` |
| `bamboo_wetlands` | `minecraft-redux:terrain/deep_wetland_channels`, `minecraft-redux:terrain/peat_soil`, `minecraft-redux:terrain/floodwater` | `minecraft-redux:vegetation/flooded_bamboo` |
| `marble_cliffs` | `minecraft-redux:terrain/marble_cliffs`, `minecraft-redux:terrain/marble_grottos`, `minecraft-redux:terrain/cliff_soil` | `minecraft-redux:vegetation/grotto_flowers`, `minecraft-redux:vegetation/sparse_lavender`, `minecraft:patch_grass_forest` |
| `tropical_basin` | `minecraft-redux:terrain/basin` | `minecraft-redux:vegetation/canopy_vines`, `minecraft:patch_grass_taiga_2`, `minecraft:patch_tall_grass`, `minecraft:patch_grass_normal` |
| `scorched_dunes` | `minecraft-redux:terrain/red_sand_soil` | `minecraft:patch_dead_bush` |
| `petrified_badlands` | `minecraft-redux:terrain/badlands_soil` | `minecraft-redux:vegetation/exposed_fossil`, `minecraft-redux:vegetation/petrified_trunks`, `minecraft:patch_grass_badlands`, `minecraft-redux:vegetation/ash_patches` |
| `ancient_forest` | `minecraft-redux:terrain/podzol_soil` | `minecraft-redux:vegetation/ancient_oak`, `minecraft-redux:vegetation/canopy_vines`, `minecraft-redux:vegetation/luminous_moss`, `minecraft:patch_large_fern`, `minecraft:brown_mushroom_old_growth` |
| `charred_forest` | `minecraft-redux:terrain/coarse_dirt_soil` | `minecraft-redux:vegetation/charred_trunks`, `minecraft-redux:vegetation/ash_layers` |
| `alpine_meadows` | `minecraft-redux:terrain/patchy_grass_soil` | `minecraft-redux:vegetation/meadow_spruce`, `minecraft-redux:highlands/flowers`, `minecraft:flower_meadow`, `minecraft:patch_grass_normal` |
| `golden_wilds` | `minecraft-redux:terrain/patchy_grass_soil` | `minecraft:flower_plains`, `minecraft-redux:golden_grass_patch`, `minecraft:patch_grass_normal` |
| `wooded_marble_cliffs` | `minecraft-redux:terrain/marble_cliffs`, `minecraft-redux:terrain/marble_grottos`, `minecraft-redux:terrain/cliff_soil` | `minecraft-redux:vegetation/grotto_flowers`, `minecraft-redux:vegetation/sparse_lavender`, `minecraft:patch_grass_forest` |

| Other former feature | Replacement components |
| --- | --- |
| `grapevine_fields_vegetation` | `minecraft-redux:vegetation/waterside_trees`, `minecraft-redux:vegetation/dry_clearings`, `minecraft-redux:vegetation/clearing_boulders`, `minecraft-redux:desert/lush/cacti`, `minecraft-redux:vegetation/shrub_lavender`, `minecraft-redux:vegetation/shrub_swaths`, `minecraft-redux:vegetation/clearing_golden_grass` |
| `theme_cypress_fields_pools` | `minecraft-redux:pools/limestone_spring` |
| `theme_tropical_basin_pools` | `minecraft-redux:pools/geothermal_spring` |

Lavender Forest and Lavender Valley both now include `vegetation/lavender`. The sparse cliff and shrubland variants retain their distinct distributions.

[Calanchi](calanchi.md) adds independent gentle limestone hills, light gray terracotta and broader soil patches with rare clay pockets, and broad freshwater springs with limestone banks. Oak/cypress placements share existing tree generators; its rock piles reuse Grapevine Fields boulders. Shrubs, short grass, golden grass, dead bushes, reeds, and lily pads also reuse existing features.

## Reuse

Add a placed-feature ID to the desired biome's `features` array at the step shown above. For example, adding `minecraft-redux:vegetation/lavender` to step 9 adds lavender without importing Grapevine Fields shrubs, clearings, or trees. No Java biome allowlist or biome tag changes are needed.

Each retained custom configured feature selects exactly one `component` on the `minecraft-redux:landscape_component` feature type. `chance` controls per-column density (or per-chunk probability for pools and landmarks); `max_height` limits vegetation altitude, and `depth` controls wetland channels. Shrubland components retain their own coherent noise fields and attempt rates rather than using the generic density setting.

Retained chunk-wide custom passes use an empty placement list; reused vanilla/Redux patches and the meadow spruce placement keep their own placement modifiers. They check the configured feature's presence in each surface column's biome, so underground cave biomes do not suppress surface generation. Shared channel implementations blend across marsh/peat variants. Soil, water, and plant suitability checks still apply.

Preserve component dependencies: channels before soil before floodwater; marble cliffs before grottos before cliff soil; trees before shrubland ground cover; sandy clearings before boulders and cacti. Shared placed features must keep a consistent relative order across biomes. Keep `golden_grass_patch` last in vegetation: Fabric appends it to vanilla Plains, Sunflower Plains, and Windswept Hills at runtime. Datagen validates the authored graph; runtime GameTests additionally validate the graph after Fabric biome modifications.

Old `theme_*` and `grapevine_fields_vegetation` configured/placed IDs and their old feature types have been removed. Update external datapacks using the table above. Existing chunks keep their blocks; newly generated chunks use independent placement random streams, so exact plant locations and densities can differ from the former combined pass.

## Validation

Wetland peat, mud, and floodwater follow the live channel floor after carving. Minecraft retains a separate pre-feature heightmap during decoration; using that old height skips lowered ground or paints raised ground at the wrong level. Regression tests retain the stale worldgen heightmap while checking restored soil, complete flooding, and surviving waterlogged bamboo. The real noise-world test samples inland Bamboo Wetlands and checks water generated by the channels.

Ancient Forest mixes regular vanilla moss patches with its luminous moss. `vegetation/regular_moss` replaces exposed soil, including luminous moss, after the luminous-ground pass. `vegetation/rare_torchflowers` and `vegetation/rare_pitcher_plants` place mature vanilla plants in occasional small patches (one patch attempt per 12 and 16 chunks, respectively). These features use a leaf-ignoring heightmap to reach the forest floor; pitcher plants require space for both halves. Their configured patches use `no_bonemeal_flower` to preserve their rarity.

`vegetation/ancient_oak` now grows a tapered, leaning trunk with curved, forked limbs, overlapping irregular crown clusters at different heights, and uneven grounded buttress roots. Its ordinary oak leaves carry calculated branch distances and can decay naturally after chopping. The complete woody skeleton is checked before placement, and the crown stays within adjacent generation chunks. Canopy vines run after giant trees so their new branches can support hanging strands.

Datagen loads the actual worldgen registries, checks feature ordering, runs composed shrubland placement against dry/waterside terrain, and checks standalone lavender in both lavender biomes, biome-boundary exclusion, and standalone shrub isolation. The themed biome GameTests run the new components through each biome's real placed-feature lists, including terrain, wetland floors, springs, trees, and cave/surface boundaries.

World-preset GameTests validate the complete runtime feature graph for normal, large-biome, and amplified presets, and the vanilla parameter-list source retained by older saves. A real noise-world test generates chunks, saves and reopens the world, then generates neighboring chunks. CI runs GameTests alongside the build on both supported Java runtimes. A successful datagen run alone does not validate Fabric's runtime additions.

## Redundancy audit and removals

The follow-up audit compared the split components with the authored Redux resources and the actual Minecraft 1.21.1 worldgen JSON in the local game JAR. It also compared existing configured and placed JSON with object-key ordering normalized. Existing placement wrappers are retained where their density, elevation, or substrate filters differ.

Removed 20 split configured/placed pairs, 38 exact duplicate configured definitions elsewhere in Redux, the redundant meadow spruce configured wrapper, and 12 exact duplicate placed definitions: 59 configured and 32 placed JSON files in total. Fifteen unused custom component implementations were removed with them. Biome arrays are deduplicated after substitution, and shared features use a consistent order compatible with vanilla and the custom terrain/clearing dependencies.

### Split vegetation replacements

| Removed configured and placed pair | Existing replacement |
| --- | --- |
| `minecraft-redux:vegetation/dandelions` | `minecraft:flower_default` |
| `minecraft-redux:vegetation/sparse_dandelions` | `minecraft:flower_plains` |
| `minecraft-redux:vegetation/cornflowers` | `minecraft:flower_plains` |
| `minecraft-redux:vegetation/alliums` | `minecraft-redux:highlands/flowers` |
| `minecraft-redux:vegetation/azure_bluets` | `minecraft:flower_meadow` |
| `minecraft-redux:vegetation/ferns` | `minecraft:patch_grass_taiga_2` |
| `minecraft-redux:vegetation/sparse_ferns` | `minecraft:patch_grass_taiga_2` |
| `minecraft-redux:vegetation/meadow_grass` | `minecraft:patch_grass_normal` |
| `minecraft-redux:vegetation/meadow_tall_grass` | `minecraft:patch_tall_grass` |
| `minecraft-redux:vegetation/meadow_short_grass` | `minecraft:patch_grass_normal` |
| `minecraft-redux:vegetation/wild_short_grass` | `minecraft:patch_grass_normal` |
| `minecraft-redux:vegetation/marsh_grass` | `minecraft:patch_grass_normal` |
| `minecraft-redux:vegetation/cliff_grass` | `minecraft:patch_grass_forest` |
| `minecraft-redux:vegetation/badlands_grass` | `minecraft:patch_grass_badlands` |
| `minecraft-redux:vegetation/golden_grass` | `minecraft-redux:golden_grass_patch` |
| `minecraft-redux:vegetation/large_ferns` | `minecraft:patch_large_fern` |
| `minecraft-redux:vegetation/brown_mushrooms` | `minecraft:brown_mushroom_old_growth` |
| `minecraft-redux:vegetation/lily_pads` | `minecraft:patch_waterlily` |
| `minecraft-redux:vegetation/dead_bushes` | `minecraft:patch_dead_bush` |
| `minecraft-redux:vegetation/clearing_cacti` | `minecraft-redux:desert/lush/cacti` |

These are role-equivalent patches rather than exact random-stream matches. Standard patches cluster plants and use their existing densities. Flower palettes can include additional vanilla flowers; taiga grass patches mix grass and ferns. Alpine Meadows already had the reused allium patch and Ancient Forest already had the large-fern patch, so those entries were deduplicated. Marsh's ordinary grass patch was likewise already present. Golden grass still uses the Redux plant and shared golden-grass patch. Sandy-clearings cacti now use the existing sand-only Redux cactus patch, so cactus occurrence in each individual clearing is probabilistic. That patch now checks air clearance beside every segment before growing, preventing invalid upper segments next to boulders.

The meadow spruce placed feature remains because it controls the two-tree density. Its configured feature is removed: the placement now directly references the existing **minecraft-redux:mountains/emerald/trees/tall/spruce_tall** tree. The alpine spruce custom pass remains because it enforces its elevation ceiling.

### Exact configured duplicates

These replacements preserve feature configuration exactly. Their distinct placed-feature density/filter wrappers remain in place and reference the canonical configured feature.

| Removed configured feature | Canonical configured feature |
| --- | --- |
| `minecraft-redux:birch/trees_forest_negative` | `minecraft-redux:birch/trees_forest` |
| `minecraft-redux:canyon/sandstone/moss_carpet` | `minecraft-redux:birch/tree_moss_base` |
| `minecraft-redux:canyon/sandstone/scattered_palms` | `minecraft-redux:canyon/sandstone/lake_palms` |
| `minecraft-redux:cherry/rock` | `minecraft:forest_rock` |
| `minecraft-redux:highlands/alpine/grass_extra` | `minecraft-redux:brushland/grass_extra` |
| `minecraft-redux:highlands/forest/creek` | `minecraft-redux:cave/thermal/lakes` |
| `minecraft-redux:highlands/forest/mid/trees_mid` | `minecraft-redux:grove/mid/trees_mid` |
| `minecraft-redux:highlands/forest/small/trees_small` | `minecraft-redux:grove/small/trees_small` |
| `minecraft-redux:highlands/forest/tall/trees_tall` | `minecraft-redux:grove/tall/trees_tall` |
| `minecraft-redux:highlands/forest/tiny/trees_tiny` | `minecraft-redux:grove/tiny/trees_tiny` |
| `minecraft-redux:highlands/steppe/bush_medium` | `minecraft-redux:highlands/arid/bush_medium` |
| `minecraft-redux:highlands/steppe/bush_small` | `minecraft-redux:highlands/arid/bush_small` |
| `minecraft-redux:highlands/temperate/trees_pos` | `minecraft-redux:highlands/temperate/trees_neg` |
| `minecraft-redux:highlands/vines_seed` | `minecraft:vines` |
| `minecraft-redux:highlands/vines_spread` | `minecraft:vines` |
| `minecraft-redux:jungle/patch_melon` | `minecraft:patch_melon` |
| `minecraft-redux:mountains/emerald/trees/mid/pine_mid` | `minecraft-redux:highlands/forest/mid/pine_mid` |
| `minecraft-redux:mountains/emerald/trees/mid/spruce_mid_m` | `minecraft-redux:highlands/forest/mid/spruce_mid_m` |
| `minecraft-redux:mountains/rocky/deepslate_extra` | `minecraft-redux:mountains/rocky/deepslate` |
| `minecraft-redux:mushroom/red_mushroom` | `minecraft-redux:dark/red_mushroom` |
| `minecraft-redux:shrubland/disk_podzol` | `minecraft-redux:dark/disk_podzol` |
| `minecraft-redux:taiga/mid/pine_mid` | `minecraft-redux:highlands/forest/mid/pine_mid` |
| `minecraft-redux:taiga/mid/spruce_mid` | `minecraft-redux:mountains/emerald/trees/mid/spruce_mid` |
| `minecraft-redux:taiga/mid/spruce_mid_m` | `minecraft-redux:highlands/forest/mid/spruce_mid_m` |
| `minecraft-redux:taiga/mid/trees_mid` | `minecraft-redux:grove/mid/trees_mid` |
| `minecraft-redux:taiga/small/pine_small` | `minecraft-redux:mountains/emerald/trees/small/pine_small` |
| `minecraft-redux:taiga/small/spruce_small` | `minecraft-redux:mountains/emerald/trees/small/spruce_small` |
| `minecraft-redux:taiga/small/spruce_small_m` | `minecraft-redux:mountains/emerald/trees/small/spruce_small_m` |
| `minecraft-redux:taiga/small/trees_small` | `minecraft-redux:grove/small/trees_small` |
| `minecraft-redux:taiga/tall/pine_tall` | `minecraft-redux:mountains/emerald/trees/tall/pine_tall` |
| `minecraft-redux:taiga/tall/spruce_tall` | `minecraft-redux:mountains/emerald/trees/tall/spruce_tall` |
| `minecraft-redux:taiga/tall/spruce_tall_m` | `minecraft-redux:mountains/emerald/trees/tall/spruce_tall_m` |
| `minecraft-redux:taiga/tall/trees_tall` | `minecraft-redux:grove/tall/trees_tall` |
| `minecraft-redux:taiga/tiny/pine_tiny` | `minecraft-redux:mountains/emerald/trees/tiny/pine_tiny` |
| `minecraft-redux:taiga/tiny/spruce_tiny` | `minecraft-redux:mountains/emerald/trees/tiny/spruce_tiny` |
| `minecraft-redux:taiga/tiny/spruce_tiny_m` | `minecraft-redux:mountains/emerald/trees/tiny/spruce_tiny_m` |
| `minecraft-redux:taiga/tiny/trees_tiny` | `minecraft-redux:grove/tiny/trees_tiny` |
| `minecraft-redux:yellowstone/lakes` | `minecraft-redux:cave/thermal/lakes` |

### Exact placed duplicates

After configured references were canonicalized, these placed definitions were also identical. Their references were replaced and the redundant resources removed.

| Removed placed feature | Canonical placed feature |
| --- | --- |
| `minecraft-redux:skylands/summer/extend_down_high` | `minecraft-redux:skylands/spring/extend_down` |
| `minecraft-redux:highlands/alpine/grass_extra` | `minecraft-redux:brushland/grass_extra` |
| `minecraft-redux:highlands/steppe/bush_medium` | `minecraft-redux:highlands/arid/bush_medium` |
| `minecraft-redux:highlands/steppe/bush_small` | `minecraft-redux:highlands/arid/bush_small` |
| `minecraft-redux:jungle/patch_melon` | `minecraft:patch_melon` |
| `minecraft-redux:mountains/emerald/trees/mid/pine_mid` | `minecraft-redux:highlands/forest/mid/pine_mid` |
| `minecraft-redux:mountains/emerald/trees/mid/spruce_mid_m` | `minecraft-redux:highlands/forest/mid/spruce_mid_m` |
| `minecraft-redux:mushroom/red_mushroom` | `minecraft-redux:dark/red_mushroom` |
| `minecraft-redux:shrubland/disk_podzol` | `minecraft-redux:dark/disk_podzol` |
| `minecraft-redux:taiga/mid/pine_mid` | `minecraft-redux:highlands/forest/mid/pine_mid` |
| `minecraft-redux:taiga/mid/spruce_mid` | `minecraft-redux:mountains/emerald/trees/mid/spruce_mid` |
| `minecraft-redux:taiga/mid/spruce_mid_m` | `minecraft-redux:highlands/forest/mid/spruce_mid_m` |

### Distinct features retained

Terrain shaping, soil horizons, supported spring basins, and flooded bamboo retain behavior absent from ordinary vanilla patches. Short canopy vines require real tree attachments and bounded strand lengths; existing Highlands vine features attach to stone. Exposed fossils differ from buried vanilla fossil templates. Clearing boulders require coherent sandy sites, while Brushland boulders require grass over dirt. Shrub swaths and their complementary golden-grass/lavender fields preserve spatial noise patterns. Grotto flowers and luminous moss require their own support and light-update behavior. Lavender remains independently reusable in both lavender biomes.
