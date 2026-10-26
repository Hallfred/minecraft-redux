# Minecraft Redux

Fabric mod for Minecraft 1.21.1 with expanded Overworld terrain generation.

Client atmosphere includes Beta-inspired lighting, sky colors, and configurable surface and underwater fog. See [atmosphere settings](ATMOSPHERE.md). Global fog distance is applied before local biome mist and haze.

## World generation

Redux has **14 naturally generated Overworld biomes**: Alpine Massif, Alpine Meadows, Ancient Forest, Charred Forest, Grapevine Fields, Cypress Fields, Marble Cliffs, Golden Wilds, Marsh, Bamboo Wetlands, Blooming Dunes, Scorched Dunes, Tropical Basin, and Petrified Badlands. The [biome guide](docs/themed-biomes.md) lists their terrain, materials, wildlife, local effects, and generation rates.

- **Larger biomes:** temperature, vegetation, continentalness, erosion, and ridge noise wavelengths are doubled. Regions are roughly twice as wide, with terrain and climate boundaries kept together; actual sizes vary by seed.
- **Mediterranean terrain:** Grapevine Fields has soft terraces, terracotta subsoil, grass, lavender, low oak bushes, and cypress/oak/birch woodland near surface water. Sandy clearings roughly 11–15 blocks across combine stone outcrops, sandstone, terracotta, and cacti. The former shrublands are consolidated into this biome.
- **Plants and wildlife:** Golden Grass is one untinted, single-block plant shared by dry biomes and Golden Wilds. Shears collect it; other breaks can drop grape seeds. Warm goats spawn in Grapevine Fields and Marble Cliffs, retaining vanilla behavior and saving, synchronizing, and inheriting their coat. Cypress trees and silver firs have growable saplings. Olive trees, olives, and snapdragons are removed.
- **Deeper oceans:** coastal shelves descend through continental slopes into basins, with broad ridges and seabed relief. Sea level remains Y=63.
- **Underground rivers:** winding inland channels carve between Y=50 and Y=78 with sufficient overhead cover. Aquifers fill the lower channel to sea level; channels can connect to caves.
- **Lava tunnels:** separate channels carve between Y=-60 and Y=-44 across the vanilla lava level at Y=-54. Bedrock remains vanilla.
- **Deeper strongholds:** layouts target Y=-54 to Y=-20, keeping rooms together above bedrock and the bottom lava layer. Taller layouts anchor at Y=-54 and extend upward.
- **Rarer structures:** vanilla placement spacing and separation are doubled, giving roughly one quarter of the candidate density. Mineshaft and buried-treasure probabilities are quartered. Stronghold ring distances are doubled, retaining 128 strongholds. Redux's removal policy excludes trail ruins, trial chambers, igloos, mansions, pillager outposts, ocean monuments, both shipwreck variants, and savanna villages.

These terrain changes apply to Default, Large Biomes, and Amplified Overworlds. Large Biomes receives the same additional doubling relative to its vanilla scale. Structure rarity changes also apply in the Nether, End, and Superflat; their terrain settings remain unchanged. Modded structure sets retain their own placement settings.

The worldgen removal policy replaces vanilla savanna plateaus with plains and windswept savannas with windswept hills. Other hot savanna climate cells remain available. It also replaces removed building materials during generation and suppresses diorite, andesite, and granite deposits. Biome structure tags do not override these removals: Grapevine Fields has savanna-village eligibility tags, but savanna villages are disabled.

Use a fresh world to review generation. Existing chunks remain unchanged, and newly explored terrain may meet them at visible boundaries. Other datapacks or mods overriding the same vanilla noise settings or density functions need compatibility work.

Useful commands:

```mcfunction
/locate biome minecraft-redux:grapevine_fields
/locate biome minecraft-redux:marble_cliffs
/locate biome minecraft-redux:bamboo_wetlands
/place feature minecraft-redux:cypress_tree
/place feature minecraft-redux:silver_fir_tree
/give @s minecraft-redux:golden_grass
/give @s minecraft-redux:lavender
/summon minecraft:goat ~ ~ ~ {"minecraft-redux:WarmGoat":1b}
```

Lithostitched and Tectonic are not dependencies. The terrain approach is inspired by [Tectonic's rewrite-squared branch](https://github.com/Apollounknowndev/tectonic/tree/rewrite-squared); Redux uses vanilla density-function types and its own feature codecs.

## Development

Use Java 21 or newer and the Gradle wrapper. After changing generators or authored worldgen definitions, generate resources before building:

```powershell
.\gradlew.bat runDatagen --console=plain
node scripts/validate-themed-assets.mjs
.\gradlew.bat build --console=plain
```

Authored biome, configured-feature, and placed-feature definitions live in `src/main/resources/data/minecraft-redux/worldgen/`. Edit those definitions directly. `registry.ReduxBiomes` owns the active biome roster, `ReduxBiomePlacement` and `OverworldBiomeBuilderMixin` select climate cells, `ThemedLandscapeFeature` builds themed terrain and vegetation, and `GrapevineVegetationFeature` handles Mediterranean bushes, clearings, and waterside trees.

All data generators live in `src/client/java/com/haugen/redux/datagen/`. `ReduxTerrainProvider` reads the original Minecraft jar and generates noise, density-function, and structure-placement overrides. `ReduxFeatureProvider` exports the Java-defined features, and `worldgen.ReduxSurfaceRules` supplies the biome surface materials for all three Overworld presets. `ReduxGrapevineProvider` generates the Grapevine vegetation entry and Golden Grass assets; the other providers generate models, recipes, loot, translations, and tags. Authored worldgen is loaded into the datagen registries without overwriting biome colors or spawns. Generated resources are checked in under `src/main/generated/`, so normal builds do not need datagen.

Data generation reloads worldgen through Minecraft's codecs and validates all 14 biomes, Overworld feature ordering, 192 Grapevine placements, surface-water-dependent tree density, plant survival, and combined sand/rock/cactus patches. It checks ocean slopes and relief, water-filled underground rivers, and lava tunnels across three seeds and all three Overworld presets, plus structure rarity and 24 complete stronghold layouts.

The Node validator checks model/texture references, duplicate packaged resources, the biome roster, decoration stages, and feature dependencies. Its reachability audit includes biome JSON, saplings, and Java biome modifications; check dynamic entry points before deleting anything it flags. CI runs it after the build.

`build` compiles common, client, and GameTest sources, validates the access widener, packages the mod, and runs headless server GameTests. These cover biome coats, plant behavior, themed terrain and landmarks, lighting, springs, vents, lightning, and a complete Bamboo Wetlands chunk through the generation pipeline. Run them independently with `.\gradlew.bat runGameTest`. Test sources are excluded from the released mod. Rendering and visual tuning still benefit from an in-game review.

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
| Golden grass | Generates in plains, sunflower plains, windswept hills, Grapevine Fields, Golden Wilds, and Blooming Dunes. Shears collect the single-block plant; other breaks have a 1/8 chance of dropping grape seeds. Plant on dirt, farmland, sand, red sand, or supported terracotta. |
| Coconut | Place the existing coconut item on a palm trunk. Three growth stages; bonemeal supported. Right-click mature fruit to collect 1-3 coconuts and reset growth. Coconuts are edible. Newly generated palms can have mature fruit below the crown. Existing palms can be planted manually. |
| Prickly pear | Generates in new desert/badlands terrain, using your two paddle models. Four growth stages and bonemeal support. Right-click mature plants for 1-2 edible fruit, leaving the plant to regrow. Break to collect the plant. Place on sand or cactus. It damages living entities touching it. |
| Grapevine | Plant grape seeds on farmland; eight growth stages, vanilla crop light/water rules, and bonemeal support. Right-click mature vines for 2-3 grapes and reset to age 3. Breaking mature vines drops grapes and seeds. Craft one grape into one seed. |

Golden grass uses a flat item icon with the same texture as its placed model. Tumbleweeds are moving, temporary entities in Golden Wilds, rendered as dead bushes; there is no collectible tumbleweed plant. Prickly pear uses its own paddle model in the inventory and hand, with vanilla cactus viewing angles and item transforms adjusted to center and size the shorter plant. Its world geometry retains closed undersides. Placed prickly pears face the player; naturally generated plants vary their model and horizontal rotation. Growth and harvesting preserve their orientation.

World generation additions affect newly generated chunks. Crop growth follows normal random-tick rules. Golden Grass uses `golden_grass.png`; grapevines use vanilla textures. Mature grape bunches and prickly pear fruit use simple native cuboid models with vanilla colored textures. Coconut item artwork retains the existing item icon.

## Plant code and assets

- `src/main/java/com/haugen/redux/content/plant/ReduxPlants.java`: block/item registration and creative tabs.
- `src/main/java/com/haugen/redux/worldgen/plant/ReduxPlantFeatures.java`: plant patches and biome placement.
- `src/main/java/com/haugen/redux/block/`: CoconutBlock, DryGrassBlock, GrapevineBlock, PricklyPearBlock.
- `src/main/java/com/haugen/redux/worldgen/tree/PalmFoliagePlacer.java`: coconut clusters on generated palms.
- `src/client/java/com/haugen/redux/client/MinecraftReduxClient.java`: cutout rendering and plant colors.
- Existing `src/client/java/com/haugen/redux/datagen/` providers: blockstates, loot, recipes, translations, tags, worldgen export.
- `src/main/resources/assets/minecraft-redux/models/block/`: hand-authored/converted plant geometry. DataGen references these models rather than overwriting them.
- `src/main/resources/assets/minecraft-redux/textures/block/desert_plants/`: your cactus/tumbleweed textures.
- `src/main/resources/assets/minecraft-redux/textures/block/coconut.png`: your coconut model atlas.
- `src/main/generated/`: generated resources, included for installation.

The existing `minecraft-redux:coconut` ID and its `age`/`facing` properties are retained. Coconut quarter-turn rotations were baked into Java cuboids with remapped face UVs because 1.21.1 does not support the Blockbench file's newer multi-axis element rotations.
