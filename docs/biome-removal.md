# Biome and wood removals

The following authored biomes are removed from the registry, biome tags and all
three world presets. Existing climate ranges are preserved and redirected:

| Removed biome | Replacement |
| --- | --- |
| Blooming Plateau | Meadow |
| Blooming Valley | Forest |
| Highlands | Temperate Highlands |
| Hot Shrubland | Shrubland |
| Jungle Mountains | Tropical Basin |
| Mountain Steppe | Alpine Meadows |
| Orchid Swamp | Marsh |
| Rocky Jungle | Tropical Basin |
| Savanna Badlands | Petrified Badlands |
| Savanna Slopes | Golden Wilds |
| Steppe | Meadow |
| Tropical Jungle | Tropical Basin |

Thirty configured features and thirty placed features exclusive to these biomes
are deleted. Shared trees, terrain and vegetation remain available to surviving
biomes, including features whose paths still contain `highlands` or `jungle`.

The vanilla removal policy covers Savanna, Savanna Plateau, Windswept Savanna,
Jungle, Sparse Jungle, Bamboo Jungle, Dark Forest and the previously removed
Snowy Beach. Vanilla registry entries stay present for saved worlds;
new climate sampling uses the replacements in `redux/worldgen-removal.json`.
The authored world presets also redirect those cells explicitly.
Removed vanilla biomes and inert structures are hidden from `/locate` completions
and rejected as command targets. Mixed biome/structure tags retain surviving
members, while tags containing no usable targets are hidden and rejected by locate.

Acacia, jungle and dark oak blocks and items are unavailable, including logs,
leaves, saplings, building blocks, signs, potted saplings and boats. Retained
authored features use these palettes directly; runtime replacements also cover
vanilla features and newly generated structure templates:

| Removed palette | Replacement |
| --- | --- |
| Acacia | Oak |
| Dark oak | Spruce |
| Jungle logs, planks, leaves, saplings and building shapes | Palm |
| Jungle signs and potted saplings without palm equivalents | Oak |

Axis, facing, stair shape, waterlogging and other compatible block properties
survive replacement. Existing chunks are not rewritten. The dead acacia/dark oak
log conversion recipes and jungle hanging-sign override are no longer generated.

After changing these resources, run `gradlew.bat clean runDatagen`, then
`gradlew.bat runGameTest build`. `BiomeRemovalGameTests` checks exclusive/shared
feature retention, all world presets, replacement tree palettes and wood-family
availability.
