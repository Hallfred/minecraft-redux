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

## Project structure

Herobrine very rarely appears in the Overworld, silently watching from 48 to 72 blocks
away. Each survival/adventure player has a saved 4–8 hour cooldown of active
Overworld play before a sighting is attempted. Sightings need visible, unobstructed
surface ground in loaded chunks and start in the player's peripheral view. He
vanishes after two seconds of direct attention, one second hidden from view,
any player approaching within 24 blocks, or twelve seconds total. There are no
sounds, attacks, drops, terrain changes, or spawn eggs. For a manual preview,
use `/summon minecraft-redux:herobrine ~ ~ ~48` in an open area and face him.

Minecraft Redux is a single Fabric mod and Gradle project. Friends & Foes content
is compiled and packaged directly into Redux; there is no separate `mobs`
subproject or nested Friends & Foes JAR.

| Location | Purpose |
| --- | --- |
| `src/main/java/com/haugen/redux/` | Common gameplay code, grouped by feature or Minecraft system. |
| `src/main/java/com/haugen/redux/block/`, `item/`, `entity/` | Block/item behaviors and unified entity implementations, including integrated mobs. |
| `src/main/java/com/haugen/redux/registry/` | Shared registries and block/item registration helpers. |
| `src/main/java/com/haugen/redux/content/` | Wood/stone catalogs and themed ocean, plant, spear, mob-integration, sighting, and removal setup. |
| `src/main/java/com/haugen/redux/compat/` | Integrated platform services and version adapters. |
| `src/client/java/com/haugen/redux/client/` | Client rendering, entity models, screens, particles, and client mixins. |
| `src/client/java/com/haugen/redux/datagen/` | Resource generation providers. |
| `src/main/resources/` | Hand-authored assets, datapacks, common mixins, service descriptors, and the single mod manifest/access widener. |
| `src/client/resources/` | Client mixin configurations. |
| `src/main/generated/` | Checked-in generated resources. Update the corresponding provider when changing these files. |
| `src/gametest/` | Server integration tests and their test-mod manifest. |
| `blockbench/` | Editable models and artwork; integrated mob originals are in `blockbench/mobs/`. |

`MinecraftRedux` calls `MobsContent.register()` during common initialization;
`MinecraftReduxClient` calls `MobsRendering.register()` for client registration.
Common source files must not depend on client classes. Shared animation state
belongs with common entities; rendering and animation models belong in the client
source set.

See [the architecture and content guide](docs/ARCHITECTURE.md) for the package
tree, one-line wood/stone declarations, generated assets, and initialization rules.

The integrated content uses `minecraft-redux:*` IDs and the same resource
namespace as the rest of Redux. Assets live in `assets/minecraft-redux/` and data
in `data/minecraft-redux/`, including structure NBT and `animations/entity/`.
Sounds are merged into Redux's sound definitions; `ReduxMobTranslations` adds
mob translations to the generated Redux language file. Existing settings remain
in `config/friendsandfoes.json`.

The namespace migration changes the old `friendsandfoes:*` content IDs; existing
saves and resource packs using those IDs need migration. Added lightning rod
variants and their oxidation/waxing behavior have been removed. Copper golems
can be built with the vanilla lightning rod and inherit their oxidation and wax
state from their copper body. Integrated items appear in vanilla Creative tabs;
there is no dedicated Friends & Foes tab.

Resourceful Lib is bundled as a dependency; Fabric API and GeckoLib remain
runtime requirements. Dependency versions live in `gradle.properties`.

Use `./gradlew build` to compile both source sets, validate the combined access
widener, package the mod, and run server GameTests. `./gradlew runClient` launches
the development client; `./gradlew runDatagen` regenerates resources.

All datagen providers belong in `src/client/java/com/haugen/redux/datagen/`.
Use `MinecraftRedux.id(path)` for Redux-owned resource and tag IDs so generated
files land under `data/minecraft-redux/` or `assets/minecraft-redux/`. Files that
extend vanilla tags or override vanilla content intentionally use `minecraft`.
Update the ID declaration and provider before regenerating; moving generated
JSON alone does not change its next output location.

Diorite, andesite, and granite are removed along with their polished blocks,
stairs, slabs, and walls. Their crafting/stonecutting recipes and block drops are
disabled. In newly generated chunks, their ore deposits leave ordinary stone
in place. Generated structures use stone blocks, stairs, and slabs instead;
walls use cobblestone walls. Existing chunks are not rewritten.

All stripped logs/stems, all-bark wood/hyphae, stripped wood/hyphae, and stripped
bamboo blocks are removed. Axes no longer strip logs, stems, or bamboo blocks.
Generated variants become ordinary logs/stems with their axis preserved;
removed acacia/jungle variants become oak logs. Hanging signs use ordinary
logs/stems or bamboo blocks in their recipes.

Concrete and concrete powder are removed in all 16 colors, including powder
recipes and block drops. Existing powder cannot harden into concrete. Structure
processors retain their concrete marker definitions; any concrete/powder left
after processing becomes stone/sand during world generation.

## Adding content and preparing merges

`MinecraftRedux.onInitialize()` lists common initialization in dependency order.
`ReduxEntities` owns entity types, spawn placement restrictions, and attributes;
feature content classes own items, Creative entries, loot hooks, and biome spawns.
Register entity types and attributes before initializing content that uses them.
Keep feature registration calls in the entry point so dependencies are visible.

Client code belongs in `src/client/java`. Keep feature renderers, model layers,
and screens together, following `NautilusRendering` and `SpearRendering`, and
call their registration methods from `MinecraftReduxClient`.

Preserve existing registry IDs when refactoring so saved worlds remain compatible.
Before merging, run `./gradlew build`; it compiles both environments, packages the
mod, validates the access widener, and runs server GameTests. Register new GameTest
classes in `src/gametest/resources/fabric.mod.json`. Biome-sensitive fixtures need
room for neighboring biome samples and separate batches when their areas overlap.

## Nautilus

Nautiluses spawn in oceans, 5–25 blocks below sea level. Use the Creative spawn
egg or `/summon minecraft-redux:nautilus` to spawn one directly.

Feed an adult pufferfish or a pufferfish bucket to tame it. Fish heal tamed
Nautiluses and allow them to breed; fish buckets return a water bucket. Babies
grow normally and inherit their tamed parent's owner. Nautiluses dry out on land.

Sneak-interact with your tamed adult to open its saddle and armor inventory.
Interact to mount, steer with movement controls and your view, and hold/release
jump to dash. Riding grants Breath of the Nautilus, which prevents drowning.

Iron, gold, and diamond Nautilus armor can be found in buried treasure,
ocean ruins, and shipwreck chests. Upgrade diamond armor with a netherite ingot
and upgrade template in a smithing table. Shears remove equipped armor.

Zombie Nautiluses can spawn as mounts for adult, trident-wielding Drowned
outside river biomes (50% chance for qualifying natural/structure spawns).
Warm oceans select the coral variant. They share taming, riding, saddle, armor,
and breathing protection with normal Nautiluses, but cannot breed or become
babies. They survive on land and burn in sunlight unless wearing body armor.

Use `/summon minecraft-redux:zombie_nautilus`, its Creative spawn egg, or
`/summon minecraft-redux:zombie_nautilus ~ ~ ~ {variant:"minecraft:warm"}`
for the coral variant.

Run `./gradlew build` to compile, package, and run the server GameTests.

## Bat visuals and Dried Ghast

Minecraft 1.21.1 already supplies the updated bat model, texture, and flying and
resting animations. Redux uses those built-in visuals.

Dried Ghasts generate with a 50% attempt chance in Nether fossils in newly
generated chunks. Placement follows VanillaBackport's deterministic fossil
placement rules and requires an empty candidate position. The block is in the
Natural Blocks Creative tab and is available with
`/give @s minecraft-redux:dried_ghast`. It can also be crafted from eight ghast
tears surrounding soul sand.

This is a decorative, waterloggable block. It retains its dry appearance in
water and never hydrates, hatches, or spawns a Happy Ghast.

## Spears and Lunge

Wooden, stone, iron, golden, diamond, and netherite spears are available
in the Combat Creative tab. Craft a spear with two sticks diagonally from the
bottom left to the center and the tip material in the top right. Upgrade a
diamond spear with a netherite ingot and upgrade template in a smithing table.
Each tier uses its material's durability, repair ingredient, and enchantability.

Left-click to jab through targets in a line, with a minimum reach of two blocks
and a maximum of 4.5 blocks (6.5 in Creative). Wait for the attack cooldown
between jabs. Hold use to brace the spear, then sprint, fall, or ride into a
target for movement-based charge damage. Faster charges can knock back and
dismount targets; the charge weakens after holding it for too long. Spears do
not mine blocks or hit through walls.

Lunge I–III is available through enchanting, enchanted books, loot, and trades.
A jab with Lunge propels the player horizontally forward, including on a miss.
It requires at least seven hunger points and cannot activate while riding,
flying, or gliding. Each activation consumes one extra durability and four
exhaustion per level.

Try `/give @s minecraft-redux:iron_spear`, then
`/enchant @s minecraft-redux:lunge 3`.

## Palm trees and plants

Palm trees grow on sand and generate near desert water. Content-removal policies are defined in
`src/main/resources/redux/`.

### Plant behavior

| Plant | Behavior and survival access |
| --- | --- |
| Golden grass | Generates in new plains, sunflower plains, and windswept hills terrain. Shears collect the shrub; breaking has a 1/8 chance of dropping grape seeds. Plant on dirt, sand, farmland, terracotta, or red sandstone. |
| Coconut | Place the existing coconut item on a palm trunk. Three growth stages; bonemeal supported. Right-click mature fruit to collect 1-3 coconuts and reset growth. Coconuts are edible. Newly generated palms can have mature fruit below the crown. Existing palms can be planted manually. |
| Tumbleweed | Generates in new desert/badlands terrain. Decorative stationary shrub using your model. Shears collect it; other tools yield 1-2 sticks. It does not roll or animate. |
| Prickly pear | Generates in new desert/badlands terrain, using your two paddle models. Four growth stages and bonemeal support. Right-click mature plants for 1-2 edible fruit, leaving the plant to regrow. Break to collect the plant. Place on sand or cactus. It damages living entities touching it. |
| Grapevine | Plant grape seeds on farmland; eight growth stages, vanilla crop light/water rules, and bonemeal support. Right-click mature vines for 2-3 grapes and reset to age 3. Breaking mature vines drops grapes and seeds. Craft one grape into one seed. |

Golden grass uses a flat item icon with the same texture as its placed model. Prickly pear uses its own paddle model in the inventory and hand, with vanilla cactus viewing angles and item transforms adjusted to center and size the shorter plant. Its world geometry retains closed undersides. Placed prickly pears face the player; naturally generated plants vary their model and horizontal rotation. Growth and harvesting preserve their orientation.

World generation additions affect newly generated chunks. Crop growth follows normal random-tick rules. Golden grass and grapevines use vanilla textures; mature grape bunches and prickly pear fruit use simple native cuboid models with vanilla colored textures. Replace these individual models/textures later if desired. Coconut item artwork retains your existing item icon.

## Plant code and assets

- `src/main/java/com/haugen/redux/content/plant/ReduxPlants.java`: block/item registration and creative tabs.
- `src/main/java/com/haugen/redux/worldgen/plant/ReduxPlantFeatures.java`: plant patches and biome placement.
- `src/main/java/com/haugen/redux/block/`: CoconutBlock, DryShrubBlock, GrapevineBlock, PricklyPearBlock.
- `src/main/java/com/haugen/redux/worldgen/tree/PalmFoliagePlacer.java`: coconut clusters on generated palms.
- `src/client/java/com/haugen/redux/client/MinecraftReduxClient.java`: cutout rendering and plant colors.
- Existing `src/client/java/com/haugen/redux/datagen/` providers: blockstates, loot, recipes, translations, tags, worldgen export.
- `src/main/resources/assets/minecraft-redux/models/block/`: hand-authored/converted plant geometry. DataGen references these models rather than overwriting them.
- `src/main/resources/assets/minecraft-redux/textures/block/desert_plants/`: your cactus/tumbleweed textures.
- `src/main/resources/assets/minecraft-redux/textures/block/coconut.png`: your coconut model atlas.
- `src/main/generated/`: generated resources, included for installation.

The existing `minecraft-redux:coconut` ID and its `age`/`facing` properties are retained. Coconut quarter-turn rotations were baked into Java cuboids with remapped face UVs because 1.21.1 does not support the Blockbench file's newer multi-axis element rotations.
