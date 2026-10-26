# Themed Overworld biomes

The natural roster contains 14 biomes: Alpine Massif, Alpine Meadows, Ancient Forest, Charred Forest, Grapevine Fields, Cypress Fields, Marble Cliffs, Golden Wilds, Bamboo Wetlands, Blooming Dunes, Scorched Dunes, Tropical Basin, Petrified Badlands, and Marsh. IDs use the `minecraft-redux` namespace and snake-case names, such as `minecraft-redux:alpine_massif`. Alpine Meadows occupy meadow climate cells near mountain ranges; the Massif occupies peak cells. Rivers and the hotter vanilla savannas retain their climate cells. The removal policy replaces vanilla savanna plateaus and windswept savannas with plains and windswept hills.

| Biome | Implemented terrain and behavior |
| --- | --- |
| Alpine Massif | Peak climate cells, scree, packed ice, dense powder snow, and tall silver firs with growable saplings. |
| Alpine Meadows | Meadow climate cells, flower-filled mountain valleys, grass, scattered silver firs, and occasional stone pillars. |
| Ancient Forest | Rare humid forest climate pockets, one surface layer of podzol over deeper dirt, massive permanent dark canopies and survival-unbreakable ancient trunks; moss and double-height ferns emit level 4 light at night and turn off during daytime. |
| Charred Forest | A narrow, rare forest climate band. Burned pine trunks emit smoke; stackable gray ash covers the ground. Hot pockets deal half a point of damage and gradually cool. |
| Grapevine Fields | Soft, irregular terraces with sloping transitions, deep terracotta subsoil, grass, dry vegetation, lavender, oak bushes, sandy stone clearings, and waterside woodland. Warm goats spawn here. Savanna-village tags remain, but the removal policy disables savanna villages. |
| Cypress Fields | Gently rolling lowlands, narrow cypresses roughly 22–29 blocks tall, and rare limestone springs. Swimming over spring limestone grants five seconds of Restoration, healing half a heart every two seconds. |
| Marble Cliffs | Raised white coastal walls with marble, calcite and smooth quartz strata; connected sea-level grottoes contain foamy succulents and luminous blue flowers on stone ledges. Goats here also use the warm coat. |
| Golden Wilds | Gold grass and foliage, oak groves with three to five planting attempts per chunk, subtle golden fog and sparse drifting dust during rain cycles and alternate evenings; moving tumbleweeds blow through loaded areas. No visible rain falls in this biome. |
| Marsh | Nearly level mud floodplains near sea level, shallow standing water and deltas with muddy banks among swamp trees, lilies and cattails. |
| Bamboo Wetlands | Reachable in warm swamp and bamboo-jungle climate cells. Hills flatten into low peat floodplains with Mossy Peat over deep peat soil on dry land and beneath broad pools and channels roughly three to five blocks deep, regular vanilla bamboo, waterlogged below the surface, and slowing peat mud. Hoed peat supports normal crops and provides two additional growth opportunities while moist. Peat can be crafted into mud bricks. |
| Blooming Dunes | Sand/silt ground cover, succulents and desert grasses, noon-only distant water mirages, and rare real oases with palms. Mirage particles stop appearing as the player approaches. |
| Scorched Dunes | Red sand and sandstone, local lightning without rain, and fulgurite deposited where lightning strikes sand. Fulgurite can be used to craft redstone lamps. |
| Tropical Basin | Lowered valley floors, jungle canopy, fog blended across 24-block biome borders with a gradual fade, low ground mist, hot pools and steam vents. Vents launch entities upward; sneaking avoids the launch. |
| Petrified Badlands | White clay/terracotta, gravel and gray ash, petrified trunks with obsidian-like hardness, and large surface ribcages. Diamond-tier mining yields petrified shards, which craft marble. |

Weathered stone pillar clusters generate occasionally in Cypress Fields, Alpine Meadows, Marble Cliffs and Petrified Badlands. Ordinary short and tall grass fills fitting lowlands and valleys. Snapdragons, olive trees and olives are removed from registrations, recipes, drops and generation. Bamboo keeps its vanilla block and item, supports buckets and submerged growth, and leaves water behind when broken.

Golden Grass is a single-block plant shared by the dry biomes and Golden Wilds, uses `golden_grass.png`, and can be potted or collected with shears. Charred Wood replaces both smoldering logs and petrified wood, using the smoldering textures and smoke with the former petrified material's hardness and shard drops. Ancient leaves use biome foliage colors; ancient trunk foundations and buttress roots reach the local soil. Marble Grass tints its top and grassy side overlays while keeping the marble base neutral, with standard block rendering in inventory.

Penguins are immune to powder-snow freezing through the vanilla entity tag.

Existing alligators, bass and catfish inhabit fitting wetlands and pools; lizards and tortoises inhabit warm dry regions; vultures inhabit the wilds, cliffs, burned forests and arid biomes. Integrated Friends & Foes biome tags include the new forest and mountain habitats. Existing spawn predicates and blacklists still apply.

Terrain detail uses layered, domain-warped noise sampled in world coordinates and seeded from the world seed. Lowlands and basins preserve the underlying hills and fade back toward neighboring biomes. Wetlands share a nearly level floodplain with winding channels, raised hummocks and banks that blend into neighboring terrain over roughly 48 blocks; cliff strata bend with the terrain, and grotto ceilings vary in height. Springs and oases have irregular, elliptical shorelines, sloping banks and water one to three blocks deep. Large landmarks are offset within their chunks rather than placed on a regular center-point grid.

Soil and sediment form variable-depth horizons: sand, peat, scree, podzol and coarse dirt can extend several blocks below the surface, followed by deeper subsoil. Grass stays on top of a thicker dirt layer. Snow and ash collect in coherent drifts instead of isolated, randomly scattered columns. These fields are independent of feature RNG and chunk generation order; existing cave air interrupts the soil profile rather than being filled.

## Textures and tuning

New materials use the uploaded fir, ancient oak, peat, marble, ash, fern, vent, moss and shard textures. Marble bricks and pillars are craftable; mossy peat and grass-topped marble use the corresponding terrain textures. Unmatched materials retain vanilla placeholders. All materials have working models, items, names, drops and applicable mining tags. Restoration reuses the regeneration icon; mist and mirages use vanilla particles, and tumbleweeds temporarily render as moving dead bushes. No external art generation is required.

Edit the checked-in biome and feature JSON in `src/main/resources/data/minecraft-redux/worldgen/` directly. The old one-off authoring and repair scripts have been removed; they copied a shared biome template and could overwrite later tuning or recreate unused features. `./gradlew.bat runDatagen` registers the authored worldgen JSON, merges shared tag and language outputs, and validates the final data without replacing biome colors or spawns:

```powershell
./gradlew.bat runDatagen --console=plain
node scripts/validate-themed-assets.mjs
./gradlew.bat build --console=plain
```

Biome climate selection is in `ReduxBiomePlacement` and `OverworldBiomeBuilderMixin`; landforms and generation rates are in `ThemedLandscapeFeature`; local weather, springs, vents and tumbleweeds are in `BiomeEnvironment`; rendering is in `ThemedBiomeEffects` and `client.atmosphere.BiomeFog`. `ReduxFogMixin` applies global atmosphere limits first, then biome mist and haze, through one injection. `ReduxSurfaceRules` owns the surface materials serialized into all three Overworld presets during data generation. A spring tries once per 14 Cypress chunks, a vent pool once per 9 Basin chunks, an oasis once per 64 Blooming Dunes chunks, and a skeleton once per 7 Petrified Badlands chunks, provided the local site is suitable.

Terrain and landmarks appear in newly generated chunks. The old biome variants are consolidated into the roster above, and feature code uses the current registry keys. Use a fresh test world when reviewing generation; existing chunks are not converted.

Terrain, pools, ores and vegetation use separate generation stages. Terrain cuts remove vein ores with their host stone; spring excavation and stone pillars finish before trees and vines. Generated luminous undergrowth initializes its light state and scheduled ticks explicitly, with random-tick recovery for older blocks.

The headless game tests cover natural climate cells, spawn integration, generated landmarks, terrace and channel geometry, flora support, fir growth, crop acceleration, drops, night lighting, spring healing, vent motion, hot ash and actual lightning conversion. Rendering is compiled and asset references are checked; visual tuning still benefits from an in-game review.

`node scripts/validate-themed-assets.mjs` checks the registered biome roster, feature references and reachability, decoration stages, models, textures, and duplicate packaged resources. The feature audit includes Java entry points so sapling trees and Fabric biome additions remain accounted for.

The headless wetland regression also generates a complete Bamboo Wetlands chunk through the real noise, terrain, and decoration pipeline. Border blending samples the biome source directly so it does not request neighboring chunks whose biome data is unavailable during generation.
