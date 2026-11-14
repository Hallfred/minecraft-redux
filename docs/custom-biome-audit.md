# Custom biome generation audit

This follow-up checks all **56 custom biomes** (47 surface biomes and 9 cave biomes), including the 17 Java-defined landscape themes. The original Calanchi, Bamboo Wetlands, Glacial Chasm and Sandstone Valley regressions remain covered.

The subsequent [surface cave investigation](surface-cave-investigation.md) identified a gap in these checks: landscape shaping can expose the older three-dimensional cave biome grid. Fixed-biome fixtures and depth-zero maps do not verify agreement between the final surface and the stored biome field. That report records the remaining issue, its effects, and additional diagnostics.

## What was repaired

- Crystal, Ice and Desert Caves had no climate entries in the authored world presets. Crystal Caves also lacked a crystal feature; Ice Caves expected ice foundations that were never placed; Desert Caves expected pre-existing sandstone. A chunk-local, biome-masked wall pass now supplies amethyst, ice or sandstone before their existing decorations. Crystal buds face and attach to their supporting walls. Desert air predicates now accept cave air, scans offset vegetation to the space above the floor, and dead bushes run after the ground replacement passes.
- Frostfire Caves required depth 1.3–2 with lowland erosion, a combination the new terrain could not supply. Their depth window is now 0.85–1.15. Valley Clearing required mountain erosion while the model flattened its river valleys; its cells now cover valley shoulders with erosion 0.05–0.65 and weirdness -0.15–0.15. These changes are applied to Normal, Large Biomes and Amplified.
- Mirage Isles and Warped Mesa required continentalness below -1.05, outside the former model range. Rare offshore island provinces now reach that range. Mainland and ordinary ocean climate ranges stay separate. A terrain-height check verifies that the selected rare islands are land above sea level.
- Desert, Stony and Windswept Spires had rock/plant decoration but no explicit spire uplift. They now receive smooth, seeded spire bodies before carvers and vegetation. Ancient Sands and Scorched Dunes also receive coherent sand ridges. These landforms blend at biome edges.
- Inland Yellowstone's legacy geothermal passes mostly required water at Y62. New springs follow local ground elevation, with calcite lining, colored mineral banks, water and steam vents.
- Emerald geodes used absolute heights 110–290 and usually attempted to generate in air. Placement now follows the local surface, then moves 20–32 blocks underground. The biome filter runs before this downward offset.
- Thermal/swamp small dripleaf configurations stacked lower halves into columns. A bounded feature now calls vanilla double-plant placement in air or water, producing exactly two matching halves and preserving each block's waterlogging; the vanilla simple-block feature itself rejects a water-filled upper block. The cactus predicate now accepts red sand. Generation writes remove plants whose support a later feature actually replaces, and luminous moss is a valid mushroom growth block.

## Verification

`CustomBiomeAuditGameTests` generates four fully decorated chunks for each biome on each of seeds **1, 8675309 and -2026**: **672 sampled chunks**. These fixtures use the real continental noise generator, registered biome features and surface rules, with a fixed biome source to separate feature failures from climate rarity. Terrain fixtures are selected from real lowlands, mountain belts, coasts or river channels as appropriate.

Every biome must produce the witnesses listed below. Spire and dune fixtures must also raise sampled ground columns by more than eight blocks compared with the noise-stage terrain. Emerald Peaks must produce more than 32 deepslate emerald ore blocks, distinguishing functioning geodes from incidental vanilla ore. Bushes, double plants and bamboo must retain valid support after decoration. Mushroom light checks are reported separately: their lighting-dependent survival can change after world generation even when their substrate remains solid.

A separate sweep uses the **unmodified multi-noise biome source and real seeded climate sampler**, with continent-relative surface depth, over up to 102,400 blocks in each direction at 256-block intervals. All 56 biomes must be observed across the three seeds. All nine cave biomes must be found at actual cave-air columns in each seed. Rare surface biomes may be absent from the bounded search area of an individual seed. The first seed additionally generates mixed-biome neighborhoods for all nine caves and the two rare islands, requiring their materials/vegetation inside their actual biome boundaries.

The existing landmark tests cover rare ancient trees and exposed fossils over larger placement samples. An additional chamber fixture exercises underground jungle trees with sufficient headroom. Small-dripleaf fixtures check valid substrates, rejection of dry blackstone, upper/lower halves and waterlogging.

Reports are regenerated by `./gradlew build`, which runs GameTests, after `./gradlew runDatagen`:

- `build/reports/biome-audit/BIOME.json`: seed, coordinates, ground range, uplift/lowering samples, surface materials, block counts and plant support findings.
- `build/reports/biome-audit/natural-selection.json`: coordinates selected by the real biome source, plus bounded-search absences for individual seeds.
- `build/reports/continents/`: climate and biome maps from datagen.

These checks establish that the registered identifying features actually place blocks and that the biomes are reachable. They are bounded samples, not a guarantee of every rare landmark in every region or a visual approval of every possible terrain shape. Deep Caves currently has an ordinary deepslate/ore identity; it has no bespoke landmark configured to restore. Wintry Forest and Wintry Lowlands intentionally share their existing snow/spruce feature palette.

## Required biome witnesses

Commas within a group mean alternatives; semicolons separate required groups. Names refer to blocks actually present in generated chunks, rather than only registered features.

| Biome | Required witnesses |
| --- | --- |
| `alpine_massif` | `scree`; `packed_ice`; `powder_snow` |
| `alpine_meadows` | `grass_block`; `spruce_log`; `dandelion`, `poppy`, `allium`, `azure_bluet`, `oxeye_daisy`, `cornflower` |
| `ancient_forest` | `luminous_moss`; `oak_log`; `moss_block` |
| `ancient_sands` | `sand`; `sandstone` |
| `bamboo_wetlands` | `peat_mud`; `bamboo`; `water` |
| `basalt_cliffs` | `basalt`; `smooth_basalt` |
| `birch_taiga` | `birch_log`; `birch_leaves` |
| `brushland` | `oak_leaves`; `short_grass`, `tall_grass` |
| `calanchi` | `clay`; `limestone`; `oak_log`, `cypress_log`; `water` |
| `cave/crystal_caves` | `amethyst_block`; `budding_amethyst`; `amethyst_cluster`, `large_amethyst_bud` |
| `cave/deep_caves` | `deepslate`; `deepslate_diamond_ore` |
| `cave/desert_caves` | `sandstone`; `dead_bush` |
| `cave/frostfire_caves` | `blue_ice`; `sculk`; `soul_fire` |
| `cave/fungal_caves` | `moss_block`; `hanging_roots`; `vine` |
| `cave/ice_caves` | `blue_ice`; `packed_ice`; `ice` |
| `cave/thermal_caves` | `blackstone`; `smooth_basalt`; `magma_block`; `clay`; `water` |
| `cave/tuff_caves` | `tuff` |
| `cave/underground_jungle` | `moss_block`; `mud`; `cave_vines`; `big_dripleaf`, `small_dripleaf` |
| `charred_forest` | `charred_wood`; `ash`; `coarse_dirt` |
| `cypress_fields` | `cypress_log`; `cypress_leaves` |
| `desert_oasis` | `sandstone`; `jungle_log`; `moss_block`; `water` |
| `desert_spires` | `sandstone`; `calcite` |
| `emerald_peaks` | `deepslate_emerald_ore`; `snow`, `snow_block` |
| `forested_highlands` | `spruce_log`; `spruce_leaves` |
| `frozen_cliffs` | `packed_ice`; `blue_ice` |
| `glacial_chasm` | `packed_ice`; `blue_ice` |
| `golden_wilds` | `oak_log`; `golden_grass` |
| `grapevine_fields` | `cypress_log`; `golden_grass`; `lavender` |
| `haze_mountain` | `oak_log`, `spruce_log`, `birch_log`; `tuff` |
| `lavender_forest` | `lavender`; `spruce_log`, `birch_log`, `jungle_log` |
| `lavender_valley` | `lavender`; `spruce_log`, `birch_log`, `jungle_log` |
| `lichen_woodlands` | `spruce_log`; `glow_lichen` |
| `marble_cliffs` | `marble`; `blue_grotto_flower` |
| `marsh` | `mud`; `small_dripleaf`; `water` |
| `mirage_isles` | `spruce_log`; `red_mushroom_block`, `brown_mushroom_block`; `mushroom_stem` |
| `moonlight_grove` | `oak_log`, `spruce_log`; `blue_orchid`; `small_amethyst_bud`, `medium_amethyst_bud`, `large_amethyst_bud` |
| `moonlight_valley` | `oak_log`, `spruce_log`; `blue_orchid`; `small_amethyst_bud`, `medium_amethyst_bud`, `large_amethyst_bud` |
| `painted_mountains` | `red_terracotta`; `purple_terracotta`, `blue_terracotta`; `yellow_terracotta` |
| `petrified_badlands` | `charred_wood`; `ash`; `terracotta` |
| `rocky_mountains` | `cobbled_deepslate`; `tuff`; `snow`, `snow_block` |
| `rocky_shrubland` | `spruce_log`; `spruce_leaves`; `short_grass` |
| `sandstone_valley` | `sandstone`; `jungle_log`; `moss_block`; `water` |
| `scorched_dunes` | `red_sand`; `red_sandstone`; `cactus` |
| `shrubland` | `oak_log`; `oak_leaves`; `short_grass` |
| `stony_spires` | `dripstone_block`; `moss_block`; `oak_log` |
| `temperate_highlands` | `birch_log`; `oak_leaves`, `spruce_leaves`, `birch_leaves` |
| `tropical_basin` | `jungle_log`; `vine`; `smooth_basalt`; `water` |
| `tundra` | `yellow_moss`; `orange_moss`; `red_moss`; `smooth_basalt_iron_ore` |
| `valley_clearing` | `short_grass`; `grass_block` |
| `warm_river` | `water`; `seagrass`, `tall_seagrass`; `clay` |
| `warped_mesa` | `cyan_terracotta`; `blue_terracotta`; `light_blue_terracotta` |
| `windswept_spires` | `spruce_log`; `spruce_leaves`; `tuff` |
| `wintry_forest` | `spruce_log`; `snow`; `snow_block` |
| `wintry_lowlands` | `spruce_log`; `snow`; `snow_block` |
| `wooded_marble_cliffs` | `marble`; `oak_log`, `birch_log`; `blue_grotto_flower` |
| `yellowstone` | `steam_vent`; `yellow_terracotta`; `orange_terracotta`; `water` |

## Existing saves

Terrain and feature repairs affect newly generated chunks; there is no retrogen. World presets serialize their biome-source palette into a save, so the newly added cave cells and revised climate intervals require a newly created world/preset to take effect. Existing saves are not silently migrated. Legacy noise-setting keys retain their previous geography, though shared biome decorations receive the repaired feature definitions in fresh chunks.
