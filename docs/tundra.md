# Tundra and Lichen Woodlands

Tundra exposes a deep deepslate horizon with broad smooth-basalt outcrops. Yellow, orange, and red moss patches interrupt the rock, with matching yellow shrubs, orange shrubs, and stunted red shrubs. Most ground remains exposed stone. Surface dirt/gravel and decorative stone veins are omitted so they do not obscure this geology.

Smooth-basalt patches host veins of `minecraft-redux:smooth_basalt_iron_ore`. The ore feature replaces only smooth basalt, including near exposed surfaces. The ore requires a stone pickaxe or better, drops raw iron with Fortune support, and can be collected with Silk Touch. Collected ore works in furnaces and blast furnaces.

Lichen Woodlands forms the transition from taiga to tundra. It retains soil among smaller deepslate outcrops, has one spruce attempt per chunk, and grows broad, coherent carpets of glow lichen. Spruce uses the existing vanilla tree; its survival filter keeps roots on soil. Surface lichen checks its own floor support and each column's biome, including above underground cave biomes.

## Natural placement

Both biomes occur in taiga climate cells in normal, large-biome, and amplified worlds. Along the climate weirdness axis, the bands are:

| Weirdness | Biome |
| --- | --- |
| Below 0.15 | Parent taiga |
| 0.15–0.25 | Lichen Woodlands |
| 0.25–0.55 | Tundra |
| 0.55–0.65 | Lichen Woodlands |
| Above 0.65 | Parent taiga |

Runtime vanilla taigas and the authored birch/wintry taiga cells use these bands. Existing river, ocean, cave, and unrelated forest climate cells are retained. The existing charred-forest interval remains separate. These are climate transition belts; boundaries with other climate families can still meet other cold biomes.

Temperatures are chilly without persistent low-altitude snow blankets, keeping the exposed rock and moss palette visible. Vanilla high-altitude freezing remains available.

## Reusable features

| Feature | Step | Purpose |
| --- | --- | --- |
| `terrain/uplifted_deepslate` | Raw generation | Deep exposed deepslate horizon |
| `terrain/deepslate_outcrops` | Raw generation | Patchier variant of the same horizon for woodlands |
| `terrain/basalt_outcrops` | Raw generation | Coherent smooth-basalt patches in deepslate |
| `ores/basalt_iron_veins` | Underground ores | Vanilla ore feature targeting smooth basalt only |
| `vegetation/{yellow,orange,red}_moss` | Vegetation | Vanilla disks restricted to exposed rock |
| `vegetation/{yellow_shrub,orange_shrub,stunted_red_shrub}` | Vegetation | Vanilla random patches on matching moss |
| `vegetation/sparse_spruce` | Vegetation | Existing vanilla spruce with sparse, soil-filtered placement |
| `vegetation/lichen_carpet` | Vegetation | Supported, noise-shaped glow-lichen carpets |

IDs above use the `minecraft-redux:` namespace. Terrain features preserve the existing silhouette, stop at cave air, and respect structure reservations. Ore generation precedes moss and shrubs; woodlands trees precede surface lichen.

## Supplied artwork

The moss, shrub, and smooth-basalt iron-ore blocks use the uploaded textures. The supplied lichen blockstate/models are wired to the existing vanilla glow-lichen block, so its visual upgrade also appears outside these biomes. Model and texture references use the Redux namespace; newer Blockbench rotations were converted to Minecraft 1.21.1-compatible rotations and missing zero-area faces were removed. The supplied animated ceiling variants and ground variants are retained.

Both biome IDs are included in biome tags, translations, and exploration advancement coverage. Existing worlds encounter the new terrain in newly generated chunks.
