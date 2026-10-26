# Architecture and adding content

The project targets **Fabric / Minecraft 1.21.1 / Java 21**, using **official Mojang
mappings**. Use `ResourceLocation`, `BuiltInRegistries`, `BlockBehaviour.Properties`,
and the APIs in the installed dependencies. Examples for newer Minecraft releases
can use different constructors or registration requirements.

## Package map

All paths below are relative to `com/haugen/redux` in their source set.

```text
src/main/java/com/haugen/redux/
├── MinecraftRedux.java              Common initialization, in dependency order
├── block/                           Block behaviors, including integrated mob blocks
├── item/                            Item behaviors and creative-tab setup
├── entity/                          All common entities; no separate mob/mobs tree
│   ├── ai/                          Brains, goals, sensors, navigation
│   ├── animation/                   Shared animation state and server data loading
│   ├── base/                        Reusable creeper/enderman behavior
│   ├── custom/                      Pufferfish creeper implementation
│   └── nautilus/                    Nautilus family and AI
├── registry/                        ReduxBlocks, ReduxItems, ReduxEntities,
│   │                                BlockRegistration, integrated registries
│   └── tag/                         Shared integrated tag declarations
├── content/                         Expansion packages and feature setup
│   ├── wood/                        WoodSet + WoodContent catalog
│   ├── stone/                       StoneSet + StoneContent catalog
│   ├── ocean/                       Nautilus, alligator, ocean-creeper setup/loot
│   ├── plant/                       Plant declarations and creative entries
│   ├── spear/                       Combat, motion, and equipment setup
│   ├── mobs/                        Integrated content bootstrap and variants
│   ├── sightings/                   Persistent Herobrine sighting controller
│   └── removal/                     Removal policies and Fabric entrypoint
├── worldgen/                        Features, placement, trees, structures, spawners
├── screen/                          Shared inventory menus; required on the server
├── network/                         Payload definitions and common network handling
├── event/                           Common events and Fabric adapters
├── compat/                          Platform services and version adapters
├── config/                          Existing integrated settings
├── advancement/                     Custom criteria
├── constants/                       Existing animation constants
├── util/                            Shared utilities
└── mixin/                           Common mixins, including mixin.mobs

src/client/java/com/haugen/redux/
├── client/
│   ├── MinecraftReduxClient.java    Client initialization
│   ├── entity/                      Models, renderers, layers, animation, Nautilus screen
│   ├── content/                     Client feature setup (mobs, spear)
│   ├── registry/                    Entity renderers and model-layer registration
│   ├── event/                       Client events
│   ├── particle/                    Client particles
│   ├── util/                        Client utilities
│   └── mixin/                       Client mixins, including mixin.mobs
└── datagen/                         Fabric providers and MaterialFamilies adapter

src/main/resources/                  Authored assets, data, services, mixin metadata
src/main/generated/                  Generated JSON, included by Fabric's datagen setup
src/gametest/                        Dedicated-server integration tests
```

Integrated classes retain their `FriendsAndFoes*` names to identify their origin,
but their implementations now live in the same system packages as other Redux
content. `content.mobs` owns their bootstrap rather than duplicating block, entity,
item, and registry package trees.

## Add a wood family

Add **one declaration inside `WoodContent`**, alongside `PALM`:

```java
public static final WoodSet CEDAR = add(WoodSet.register("cedar", "Cedar"));
```

This registers `cedar_log`, `cedar_planks`, `cedar_stairs`, `cedar_slab`,
`cedar_fence`, `cedar_fence_gate`, `cedar_door`, `cedar_trapdoor`,
`cedar_pressure_plate`, and `cedar_button`, with matching block items. It also adds
creative entries, standard wood fire behavior, and client cutout layers for doors
and trapdoors. Full sets use vanilla oak sounds and block-set behavior.

`WoodContent.sets()` is the catalog consumed by **all providers**. A declaration
outside that catalog needs to be included in the owning feature's initialization
and providers. Registering a block alone does not enroll it in automatic datagen.

Access a member with `WoodContent.CEDAR.log()`, `.planks()`, or
`.shapes().get(WoodSet.Shape.STAIRS)`. Each shape has a stable ID suffix and English
label. The catalog follows declaration order; its exposed snapshots and a set's
shape map are immutable.

Provide these authored textures in `assets/minecraft-redux/textures/`:

```text
block/cedar_log.png
block/cedar_log_top.png
block/cedar_planks.png
block/cedar_door_bottom.png
block/cedar_door_top.png
block/cedar_trapdoor.png
item/cedar_door.png
```

Run `./gradlew runDatagen`. Models and blockstates use vanilla templates; stairs,
slabs, fences, gates, plates, and buttons reuse the planks texture. Datagen writes
recipes and unlock advancements, loot tables, block/item tags, and English
translations. Double slabs drop two items; doors drop once from the lower half.
There is no per-family JSON or provider registration to copy.

Palm uses `registerBasic("palm", "Palm")` to retain its existing log/planks palette.
Its leaves and custom sand-growing sapling remain declared in `ReduxBlocks`, with
their existing providers. Tree growers, foliage, biome placement, and specialized
behaviors are optional additions; they require their own feature definitions.
Stripped logs and all-bark wood are deliberately excluded because Redux removes
those content types.

## Add a stone family

Add **one declaration inside `StoneContent`**:

```java
public static final StoneSet LIMESTONE = add(StoneSet.register("limestone", "Limestone"));
```

This registers the base block, stairs, slab, and wall with stone properties and
matching items. Add `block/limestone.png`, then run datagen. The same providers
generate models, crafting and stonecutting recipes, loot, mining/material tags,
translations, and creative entries. The base drops itself; natural deposits and
alternate drops are separate feature decisions. The catalog starts empty so this
refactor introduces no additional stone content.

## Feature and registry ownership

`registry.ReduxBiomes` owns the ordered biome catalog, named keys, and vanilla
sources used to inherit biome tags. Use `keys()` or `definitions()` to enumerate
the catalog and `byName()` for a checked lookup. The public catalog views are
immutable; adding a biome includes its tag source in the same declaration.

`ReduxWorldGeneration.register()` owns feature codecs, tree codecs, placement
modifiers, and biome feature additions. All terrain code lives under `worldgen/`,
including `feature/`, `tree/`, and `ReduxSurfaceRules`. Worldgen keys remain in
`worldgen.ReduxConfiguredFeatures`, shared by saplings and datagen.

`content.plant.BiomePlants` owns decorative biome plants as concrete block values,
and uses `BlockRegistration` for their items and pots. `content.wood.WoodContent`
owns Palm and the Cypress tree. `CypressTree` keeps its legacy building-block IDs
for saved worlds, while the removal policy controls their availability. It also
registers sign block-entity support directly. Flower-pot constructors provide the
vanilla lookup; no separate pot or sign hook catalogs are needed.

All generators and their validation helpers live in the client source set's
`datagen/` package. `ReduxTerrainProvider` generates vanilla terrain overrides;
`ReduxFeatureProvider` exports Java-defined configured and placed features.
Client rendering stays in `client/`. Keep generated JSON unchanged when moving
code unless a data change is explicitly intended.

`ReduxFogMixin` is the single fog injection. It applies atmosphere distance
limits and then calls `client.atmosphere.BiomeFog` for local mist and haze.
Disabling atmosphere settings does not disable biome effects. Keep this order
explicit when adding fog behavior rather than relying on mixin application order.

Use `BlockRegistration.withItem(path, block)` for a normal block/item pair, its
item-properties overload for edible or special items, and `withoutItem` for crops
with a separate seed item. Use `ReduxItems.register(path, item)` for custom items.
These helpers use `Registry.register` and `MinecraftRedux.id` and retain concrete
types; they do not add creative entries implicitly.

`ReduxEntities` owns the original Redux entity types, spawn restrictions, and
default attributes. Integrated entities retain their existing lifecycle in
`registry.FriendsAndFoesEntityTypes`. Keep type and attribute registration before
feature declarations that reference those types. Large themes can have their own
registry helper under `content.<theme>` and an explicit initialization call in
`MinecraftRedux`. Do not register content during a tick, a reload, or datagen.

For another ocean mob, put its common implementation and AI in `entity` (or a
family subpackage), register its type/attributes, and put eggs, loot, and biome
setup in `content.ocean`. Put models/renderers in the **client** source set and
register them from `MinecraftReduxClient` or a client feature helper. Mob AI and
assets differ enough that a universal mob factory would hide useful behavior.

Inventory menus and payload definitions must be common: both environments need
them for synchronization. The actual inventory **screen** and renderer remain
client-only. Shared animation math and loaded animation data also stay common;
Minecraft client model types never belong in common entity classes. Loom's split
source sets enforce this dependency boundary.

## Resources and verification

Java packages do not determine resource IDs. Keep `minecraft-redux:*` registry
IDs, JSON references, translation keys, texture paths, NBT, and animation lookup
names stable when moving Java code. Mixin configuration package/plugin names,
Fabric entrypoints, reflection strings, and `META-INF/services` filenames and
implementations **do** follow Java package moves and must be updated together.

`MaterialFamilies` adapts shared wood/stone definitions to vanilla `BlockFamily`
model and recipe generators in the client/datagen source set. Specialized plant
models remain hand-authored; their provider references those models. Datagen never
needs to overwrite their geometry. Vanilla recipe overrides retain their
`minecraft` namespace.

Generate resources, then build in separate invocations so generation completes
before the build reads resource outputs and creates archives:

```powershell
.\gradlew.bat runDatagen
.\gradlew.bat build
```

`build` compiles common, client, and GameTest sources; validates the access
widener; packages the mod; and runs server GameTests. Inspect generated changes
before committing. Register new GameTest classes in the test mod's manifest.

The refactor also removes candidate sorting/allocation from the copper golem's
nearest-player sensor, avoids a stream allocation in Herobrine's per-tick proximity
check, and reuses positions in the palm water filter. Existing search bounds,
distance comparisons, tie ordering, random calls, and placement rules are retained.
These are local allocation/complexity improvements, not benchmark claims.

Fabric reference: [Data Generation Setup for 1.21.1](https://docs.fabricmc.net/1.21.1/develop/data-generation/setup).
