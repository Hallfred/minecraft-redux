# Natural palm generation — Fabric 1.21.1 / Mojang mappings

Apply on top of the working four-variant palm implementation and sand support.
This package adds four common classes and updates ReduxWorldgenProvider.

## Behavior

- Natural generation is enabled only in minecraft:desert.
- Two candidate positions per desert chunk, not two guaranteed trees.
- Uses the world's surface height, then checks palm-sapling ground suitability.
- Requires exposed SOURCE water within a circular horizontal radius of six blocks.
- Water surface block must be 1–3 blocks below the bottom log position. A bank
  with its ground block level with the water block has a difference of 1.
- Only the top block in each searched column is considered; underground pools,
  covered water, flowing water and lava do not qualify.
- Rivers, ponds and coastal water can qualify. The palm's base must still be in
  the desert biome: this does not add palms to the river or beach biomes themselves.
- The existing palm selector chooses between all four variants with equal chances.
- Existing full-shape clearance checks and wrought-base ground checks still apply.
- Saplings and direct /place feature minecraft-redux:palm commands remain usable
  away from water. The proximity rule belongs to natural placement only.
- Generation happens once as new chunks are decorated. This does not periodically
  spawn trees, scan existing chunks, retrofit old terrain or create oases.

## Installation

1. Copy the included src directory into your project root. Replace the existing
   ReduxWorldgenProvider with the included version. Do not leave duplicate classes
   if you previously moved that provider to a different source directory.

2. In MinecraftRedux.java add this import:

```java
import com.haugen.redux.worldgen.ReduxWorldGeneration;
```

Inside your existing onInitialize(), AFTER block registration:

```java
ReduxTreePlacers.register(); // existing: keep once
ReduxBlocks.register();     // existing: keep once
ReduxWorldGeneration.register(); // new
```

Keep your other initialization calls. Call ReduxWorldGeneration.register() once
from the common initializer, not MinecraftReduxClient. It registers the placement
modifier type and attaches the placed feature to deserts. No mixins are added.

3. In MinecraftReduxDataGenerator.java add:

```java
import com.haugen.redux.worldgen.ReduxPlacedFeatures;
```

Extend the existing buildRegistry() method to include BOTH registrations:

```java
@Override
public void buildRegistry(RegistrySetBuilder registryBuilder) {
    registryBuilder.add(Registries.CONFIGURED_FEATURE, ReduxConfiguredFeatures::bootstrap);
    registryBuilder.add(Registries.PLACED_FEATURE, ReduxPlacedFeatures::bootstrap);
}
```

Retain any other bootstrap registrations you already have. RegistrySetBuilder,
Registries, and ReduxConfiguredFeatures were imported for your earlier setup.
The existing pack.addProvider(ReduxWorldgenProvider::new) stays unchanged.

4. Run datagen, build and launch:

```powershell
.\gradlew.bat runDatagen
.\gradlew.bat build
.\gradlew.bat runClient
```

Use ./gradlew on Linux/macOS.

Confirm the new generated file exists:

`src/main/generated/data/minecraft-redux/worldgen/placed_feature/palm_near_water.json`

Keep the existing five configured features as well. Commit the new Java files,
integration edits, and generated JSON together.

## Verification in Minecraft

Use a new test world, or travel into genuinely ungenerated terrain. A new world
is easier for repeatable testing. You can locate a desert with:

```mcfunction
/locate biome minecraft:desert
```

Explore desert banks beside rivers, ponds or the coast. Palms are intentionally
sparse; not every eligible bank or chunk gets one. Use F3 to check the biome at
an expected base location, especially along river/beach boundaries.

Check:
- Palms appear near surface water on suitable desert ground.
- Dry desert interiors and non-desert terrain do not receive these palms.
- The four variants appear over a sufficiently large area, with normal decay.
- Grass/dirt/sand/red-sand sapling growth still works away from water.
- Previously generated chunks remain unchanged.

The existing /place feature minecraft-redux:palm command tests tree shapes ONLY;
it bypasses the new placed-feature filters and cannot verify natural generation.

If the registry reports an unknown near_surface_water type, verify the new
common initialization call. If palm_near_water is missing, verify buildRegistry's
PLACED_FEATURE registration, rerun datagen, and confirm generated resources are
included in the build (as for your existing tree features).

## Tuning after the first in-game pass

Edit ReduxPlacedFeatures.java, then rerun datagen:
- CountPlacement.of(2): change the number of attempts per chunk.
- new NearSurfaceWaterFilter(6, 3): horizontal radius and maximum base-to-water
  height difference. Codec limits are radius 1–12, height difference 1–8.

Keep two attempts initially. Obstructions, terrain and biome boundaries all affect
successful density; evaluate a real shoreline before increasing it.

## Validation status

Source and integration reviewed against the current project and Fabric worldgen
architecture. No Java compilation, datagen execution or Minecraft world-generation
test could be run here because a working Java 21 runtime is unavailable. Actual
spawn density needs your in-game test before committing to release balance.
