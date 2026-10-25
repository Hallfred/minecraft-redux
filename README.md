# Minecraft Redux

## Setup

For setup instructions, please see the [Fabric Documentation page](https://docs.fabricmc.net/develop/getting-started/creating-a-project#setting-up) related to the IDE that you are using.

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
