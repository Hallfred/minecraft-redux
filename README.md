# Palm variants — Fabric 1.21.1, Mojang mappings

Incremental update for the WORKING palm-tree + sand-support implementation.
Copy this package's src directory into your project root, replacing the five
matching Java files. Keep your existing PalmSaplingBlock, ReduxBlocks,
ReduxTreePlacers, constructor invoker mixins, and initialization calls.

## What this changes

- Adds straight, wrought and messy tree patterns recovered from your NBT exports.
- Retains the original working two-segment palm as a fourth variant.
- minecraft-redux:palm now selects one of the four paired designs with equal probability.
- Each tree is rotated randomly by 0, 90, 180 or 270 degrees.
- Trunk and canopy always use the same variant and rotation for clearance and placement.
- Keeps sand/red-sand support and preserves sand under all ground-level logs.
- The wrought tree's extra base log is retained. Both base logs require suitable
  ground beneath them. Uneven ground may prevent this variant from growing.
- Full geometry and ground checks happen before writing any tree blocks.
- Existing generated trees are not modified; new growth uses the new patterns.
- No biome spawning is added. Trunks/canopies are paired as exported, not mixed
  into every possible combination yet.

## Exact source changes

Replace:
- src/main/java/com/haugen/redux/worldgen/tree/PalmShape.java
- src/main/java/com/haugen/redux/worldgen/tree/PalmTrunkPlacer.java
- src/main/java/com/haugen/redux/worldgen/tree/PalmFoliagePlacer.java
- src/main/java/com/haugen/redux/worldgen/ReduxConfiguredFeatures.java
- src/client/java/com/haugen/redux/datagen/ReduxWorldgenProvider.java

If you moved ReduxWorldgenProvider elsewhere, replace its contents there instead
of leaving two copies of the same fully qualified class.

No changes to your existing sapling TreeGrower, mixin JSON, or datagen registration
are needed: they continue to use ReduxConfiguredFeatures.PALM and the same providers.

## Generate and run

Windows:

```powershell
.\gradlew.bat runDatagen
.\gradlew.bat build
.\gradlew.bat runClient
```

Use ./gradlew on Linux/macOS.

The configured_feature directory should now contain palm.json (selector),
palm_original.json, palm_straight.json, palm_wrought.json, and palm_messy.json.
Commit these generated files and the Java changes together.

## Test commands

On clear flat grass or sand, use one command per location (move between tests):

```mcfunction
/place feature minecraft-redux:palm_original ~ ~ ~
/place feature minecraft-redux:palm_straight ~ ~ ~
/place feature minecraft-redux:palm_wrought ~ ~ ~
/place feature minecraft-redux:palm_messy ~ ~ ~
```

To test random selection:

```mcfunction
/place feature minecraft-redux:palm ~ ~ ~
```

Existing palm saplings also select randomly through this same feature. Selection
is one attempt: an obstructed variant/rotation can fail even when another could
fit. Bonemeal can be tried again. No automatic retry is performed in one attempt.
Leave at least six blocks horizontally clear around the base and eleven vertically.

## Design adjustments

The exact exported logs, their vertical orientation, and relative positions are
preserved. The three exports determine dimensions; they are not forced to eight
logs tall. Air and persistent leaf states from the NBT are NOT imported.

| Pattern | Logs | Leaves | Adjustment |
| --- | ---: | ---: | --- |
| Original | 8 | 30 | Existing working shape |
| Straight | 7 | 29 | 4 leaf connections added |
| Wrought | 10 | 40 | 11 leaf connections added |
| Messy | 7 | 92 | 6 leaves moved inward; 15 connections added |

Six leaves in the messy export were more than six Manhattan steps from ANY log.
Connecting leaves alone could not keep them supported. Those six were moved one
to three blocks inward before adding support paths. This changes the outer shape
slightly; please review it in-game before accepting the design. No extra logs were
added. The support additions also make parts of the canopies thicker.

geometry-report.json records every adjustment in the ORIGINAL export coordinates.
patterns.json records the finished coordinates relative to each tree base.
Java's PalmShape is the runtime definition; these two JSON files are documentation,
not Minecraft resources. They need not be placed under src/resources.

## Verification

Run `python3 verify_geometry.py` to reproduce geometry checks for all 16
variant/rotation combinations. All leaves have a face-connected path of at most
six steps from a log, and no leaf overlaps a log. The configured foliage provider
uses normal nonpersistent leaf states; runtime TreeFeature handles support updates.

In Minecraft check:
- Each command produces the intended shape in multiple rotations.
- Saplings produce all four variants over repeated growth attempts.
- Leaves remain intact before chopping and decay after ALL logs are removed.
- Sand/red sand remains beneath every base log.
- Removing support beneath the wrought tree's secondary base location prevents
  that placement attempt without partial writes.
- Blocking a trunk or canopy position prevents that attempt without overwriting
  the obstacle; saplings are restored after failed growth.

Java compilation/datagen/runtime tests have NOT run in the creation environment,
which has no working Java 21 runtime. Geometry tests passed; run the Gradle tasks
and in-game checks above before merging.
