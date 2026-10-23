# Minecraft Redux

Fabric mod for Minecraft 1.21.1 with expanded Overworld terrain generation.

## World generation

- **Larger biomes:** temperature, vegetation, continentalness, erosion, and ridge noise wavelengths are doubled. This makes biome regions roughly twice as wide (roughly four times the area), while keeping coastlines, rivers, and mountain biomes tied to their terrain. Individual biome sizes still vary by seed.
- **Grapevine Fields:** a Mediterranean transition in the cooler part of the warm, dry savanna climate band. Swaths of low oak bushes and scattered flowers give way to open clearings of two-block golden grass. Ground cover and trees are relatively sparse overall. Oak, birch, olive, and cypress woodland grows within ten blocks of nearby surface water, including creeks, rivers, and lake shores. Underground water does not attract surface trees.
- **Grapevine Shrublands:** the plateau counterpart to Grapevine Fields, with sparser bushes and golden grass, lavender, snapdragons, and scattered olive trees, cypresses, and pines. Trees grow more densely near water. Both biomes retain normal ores, caves, springs, wildlife, and appropriate Overworld structures. Hotter savannas remain available.
- **Olive groves:** rare clusters of two to four branching olive trees grow on soil in both Grapevine biomes, with approximately one placement attempt per twenty eligible chunks. They can grow away from water. Olive leaves can drop edible olives, and saplings grow the same olive tree configuration.
- **Sandy rock patches:** irregular dry clearings approximately 11–15 blocks across combine sand, stone and andesite outcrops, and small groups of cacti. They follow gentle slopes and are more frequent in shrublands, where outcrops can have multiple rock masses. Ground cover grows around the patches rather than on their sand.
- **Flowers:** lavender and snapdragons share the existing sparse flower placements in both Grapevine biomes. Snapdragon is a two-block flower; breaking either half yields one plant. Both flowers use their supplied colors without biome tinting, attract pollinating bees, duplicate with bone meal, and are available in Natural Blocks. Snapdragon patches also grow in Cypress Fields and Prairie.
- **Warm terrain accents:** small terracotta and sandstone pockets break up sandy clearings, with shallow sandstone beds and occasional warm-colored blocks in rocky outcrops. Sand, stone, and andesite remain the dominant materials.
- **Warm goats:** tan-coated goat herds spawn in both Grapevine biomes. They keep vanilla goat behavior, horns, milk, and screaming-goat mechanics. Their coat is synchronized to clients, survives saving and travel to other biomes, and is inherited from either parent when breeding. Existing goats and goats spawned in other biomes retain their normal coat.
- **Golden grass:** a separate, untinted golden plant with lower and upper halves, available in the Natural Blocks creative tab. Both Grapevine biomes also have a warm golden grass-block tint. Shears collect the plant; other breaks can drop wheat seeds. It can be composted and burns like vanilla tall grass.
- **Deeper, varied oceans:** a shallow coastal shelf descends gradually through a continental slope into deep basins, retaining the existing offshore depth targets. Broad basins and winding ridges add seabed relief, fading out toward the shelf and mushroom islands. Land-side spline anchors and sea level (Y=63) stay unchanged.
- **Underground rivers:** winding channels carve through inland terrain with sufficient overhead cover, between Y=50 and Y=78. Aquifer floodedness and barrier controls fill the lower channel to sea level, leaving room above the water. They can connect to existing caves.
- **Lava tunnels:** separate winding channels carve between Y=-60 and Y=-44, crossing the vanilla lava level at Y=-54. Bedrock generation stays vanilla.
- **Deeper strongholds:** layouts target Y=-54 to Y=-20, keeping their rooms together and above bedrock and the bottom lava layer. Taller layouts anchor at Y=-54 and extend upward as needed.
- **Rarer structures:** vanilla structure placement grids have twice the spacing and separation, for roughly one quarter of the candidate density. Mineshaft and buried treasure probabilities are quartered instead. Stronghold ring distances are doubled while retaining all 128 strongholds. Biome eligibility and structure exclusions still affect actual counts.

The terrain changes apply automatically to Default, Large Biomes, and Amplified Overworlds. Large Biomes receives the same additional doubling relative to its vanilla scale. Structure rarity changes apply across the Overworld, Nether, and End, including structures enabled in Superflat. Nether, End, and Superflat terrain settings are unchanged. Modded structure sets are not modified.

Use a new world to see the complete result. Existing chunks are not regenerated; newly explored terrain uses the new settings and can meet older terrain at visible boundaries. Other mods/datapacks that override the same vanilla noise settings or terrain density functions require compatibility work.

Find the new biomes with `/locate biome minecraft-redux:grapevine_fields` and `/locate biome minecraft-redux:grapevine_shrublands`. Golden grass is also available with `/give @s minecraft-redux:golden_grass`.

Get lavender with `/give @s minecraft-redux:lavender`; the duplicate `lavender_bush` block and item have been removed. Snapdragon is available as `minecraft-redux:snapdragon`. Goat spawn eggs produce warm goats in either Grapevine biome. To explicitly summon a warm goat elsewhere, use `/summon minecraft:goat ~ ~ ~ {"minecraft-redux:WarmGoat":1b}`.

Place an olive grove on clear soil within either Grapevine biome with `/place feature minecraft-redux:olive_grove`.

All fifteen biomes in `registry/ReduxBiomes` generate naturally. The supplied biome and feature data has been adapted to Minecraft 1.21.1 and the `minecraft-redux` namespace:

| Biome | Climate and features |
| --- | --- |
| Marsh | Temperate swampland, muddy surfaces, cattails, and water deltas |
| Bamboo Wetlands | Warm wetlands with bamboo, shoreline plants, and water patches |
| Golden Wilds | Dry savanna grasslands with golden ground cover and rocky outcrops |
| Cypress Fields | Warm temperate forest transitions with cypress, olive trees, and flowers |
| Blooming Dunes | Flowering desert with succulents, desert grass, and sandstone |
| White Cliffs | Temperate rocky coasts with calcite cliffs |
| Prairie | Open temperate plains with grass and scattered flowers |
| Alpine Clearings | Mountain meadows with grass and flowers |
| Alpine Highlands | Windswept highlands with stone, grass, and conifers |
| Tropical Shores | Warm sandy beaches with coastal vegetation |
| Tropical Woods | Humid jungle woodland with dense vegetation |
| Tropical Basin | Low tropical wetlands with muddy ground, water, and shoreline plants |
| Scorched Dunes | Arid red-sand dunes with terracotta, succulents, and scorched grass |
| Grapevine Fields | Mediterranean bushes, golden clearings, lavender, and olive groves |
| Grapevine Shrublands | Drier Mediterranean plateaus with pines and sandy rock patches |

Olive and cypress include saplings, leaves, logs, stripped logs, wood, planks, stairs, slabs, fences, gates, doors, trapdoors, buttons, pressure plates, signs, and hanging signs. Lavender, desert grass, scorched grass, and all seven succulent varieties have potted forms. Cattails are two-block shoreline plants with a waterloggable lower half; their leaves use the biome grass tint while the seed heads retain their own color. The dry grasses use their supplied colors without biome tinting.

Use `/locate biome minecraft-redux:cypress_fields`, `/place feature minecraft-redux:olive_tree`, or `/place feature minecraft-redux:cypress_tree` to inspect the new content. Cedar references in the supplied alpine features currently use spruce blocks and a vanilla spruce shape; unrelated Nature's Spirit flowers and terrain materials use vanilla equivalents where Redux has no corresponding block.

Lithostitched is not required for these definitions. Redux registers its own feature, trunk, and foliage codecs, extends vanilla Overworld climate entries, and serializes biome surface rules into the existing noise presets. No supplied feature requires a Lithostitched codec. Its worldgen modifiers would be useful for a future compatibility layer that needs to patch other mods' worlds dynamically.

The approach is inspired by [Tectonic's rewrite-squared branch](https://github.com/Apollounknowndev/tectonic/tree/rewrite-squared), particularly its combination of channel density functions and aquifer controls. This implementation uses vanilla density function types and has no Tectonic dependency. It does not import Tectonic's full terrain system.

## Development

Use Java 21 or newer and the Gradle wrapper:

```powershell
.\gradlew.bat runDatagen
.\gradlew.bat build
```

`ReduxWorldgenProvider` in `src/client/java/com/haugen/redux/client` contains the generation parameters. It reads the original Minecraft jar, modifies the relevant worldgen definitions, and writes the resulting JSON to `src/main/generated`. Those resources are checked in and included in the mod jar, so normal builds do not need to run data generation.

`ReduxGrapevineProvider` generates the original Mediterranean biome definitions and golden grass assets. `ReduxContentProvider` generates models, loot, recipes, translations, and tags for the supplied plants and wood textures. Additional biome, configured-feature, and placed-feature definitions live in `src/main/resources/data/minecraft-redux/worldgen`. `ReduxWorldGen` registers custom codecs, `ReduxBiomePlacement` selects natural climate cells, and `ReduxSurfaceRules` provides biome surface materials. `OverworldBiomeBuilderMixin` retains the existing terrain and river boundaries across all three Overworld presets; cold portions of shared coast entries retain their vanilla biomes. `GrapevineVegetationFeature` uses seed-dependent continuous noise for bush swaths and clearings; shrubland pines retain vanilla spruce wood and leaves.

After changing generation parameters, run `runDatagen` before building. Data generation also reloads all worldgen registries using Minecraft's codecs and checks interpolated terrain columns for water with air above it, lava with air above it, and deep ocean floors across three seeds and all three supported presets. Ocean checks sample the full offshore slope for sudden steps and require at least 24 blocks of seabed variation across 48 deep basin columns per seed and preset. It also compares structure candidate densities over a 2048-by-2048-chunk area, checks stronghold ring spacing and count, and generates 24 complete stronghold layouts to verify depth, bedrock clearance, and portal rooms. These checks do not replace visual inspection or full world generation testing.

Grapevine validation checks actual Overworld climate selection, retained hot savannas and rivers, and 384 feature placements on bounded flat test terrain, including vanilla and Redux trees. It checks lavender and snapdragons in each Grapevine variant, olive and cypress presence, double-plant half pairing, plant survival, combined sand/rock/cactus patches, nearby-water tree density, exclusion of underground water, and writes remaining within neighboring chunks.

It also validates 64 groves of actual olive trees, excludes groves from sand and other biomes, and checks that terracotta and sandstone accents generate in both Grapevine biomes. Registry validation includes all supplied worldgen data, natural placement for all fifteen biomes, feature ordering across the entire Overworld biome source, and parent-model and texture references.

`build` also runs headless server game tests for biome-based goat coats, save/load compatibility, synchronized coat data, coat inheritance, lavender consolidation, olive and cypress sapling growth, new plant survival and drops, snapdragon half removal and single drops, waterlogged cattail removal, wood drops, and sign block entities. Tests also check runtime Overworld feature ordering. Run these independently with `.\gradlew.bat runGameTest`. Test sources live in `src/gametest` and are excluded from the released mod jar.

## License

This template is available under the CC0 license. Feel free to learn from it and incorporate it in your own projects.
