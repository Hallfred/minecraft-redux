# Resource usage optimisations

Redux applies data sharing, lazy allocation and reduced work in frequently called code,
inspired by [Sodium](https://github.com/CaffeineMC/sodium/tree/1.21.1/stable),
[ModernFix](https://github.com/embeddedt/ModernFix/tree/1.21.1), and
[FerriteCore's memory optimisation summary](https://github.com/malte0811/FerriteCore/blob/1.21.1/summary.md).
The Redux-specific changes below are original implementations. The client also bundles
upstream Sodium as its rendering engine, including in IDE development runs. See the
[development setup](../README.md) for the pinned version and launch instructions.

## Changes

| Path | Resource savings | Lifetime and correctness |
| --- | --- | --- |
| Landscape biome sampling | Reuses climate samples across themed features instead of allocating a `HashMap`, `BlockPos` keys and capturing lookup functions for every feature. Hits allocate no objects. | One lazy, 1,024-slot cache per chunk decoration pass, about 16 KiB of array payload with compressed references. Full coordinate comparisons handle collisions; misses replace one slot. Preserves vanilla seeded biome zoom and direct climate sampling without loading distant chunks. |
| Structure terrain checks | Primitive long-to-object maps avoid boxed coordinate keys, map nodes and a capturing function on every column lookup. | Local to one structure validation. Existing base-column generation and suitability rules remain in use. |
| Village foundations | Primitive long sets/maps avoid boxed positions and per-entry hash nodes. | Local to one processing call; foundation depth, materials and authored-block protection are preserved. |
| Environmental water effects | Primitive entity IDs, one mutable position per entity and one block-state read per depth reduce temporary objects and repeated world reads. | Deduplication still covers overlapping player scan areas and resets every scan. |
| Keyframe rendering | Resolves model bones and flattens channels once per model/definition. Rendering walks cached arrays and uses a direct binary search instead of allocating capturing callbacks and traversing maps/lists per frame. | Weak model keys release discarded models. Animation snapshots and explicit clearing invalidate bindings after reload or disconnect. Cached values contain model parts, never the owning model. |
| Animation interpolation | Reuses the context, target vector and working vector even when a target changes. Direct model-part keys eliminate per-frame `toString()` keys. Position and rotation maps are created only when used. | Server timing avoids both model interpolation maps. Weak model-part keys allow obsolete renderer parts and their interpolation state to be collected after reloads. Each context owns both vectors, preserving caller state. |
| Entity threshold queries | Tumbleweed counts stop after four matches; sighting checks stop at the first apparition. Bounds and predicates use Minecraft's existing entity-section query. | Keeps default spectator filtering and avoids constructing complete result lists for existence/count-limit checks. Environmental scans also skip empty worlds. |
| Sighting cooldowns | Primitive integer values remove boxed countdowns and map nodes, including a fresh `Integer` on each online player's decrement. | UUIDs, saved NBT values, random cooldown ranges and online-only countdown rules are preserved. Empty servers skip the lookup entirely. |
| Animation network sync | Encodes a loaded snapshot once and reuses its NBT bytes for subsequent recipients instead of rebuilding all codec/NBT objects per player. | Trades one cached byte array for less repeated CPU work and temporary allocation. Snapshot identity invalidates it; a weak reference avoids retaining obsolete definitions. The byte array is cleared on server stop, temporary Netty buffers are released in `finally`, and packet framing remains unchanged. |

The caches never retain worlds across decoration passes, and sample data is not shared
across generation threads, dimensions or generators. Exceptions restore the previous
decoration scope. Cache eviction changes the amount of work, not sampled biome values.

## Validation

Run data generation first, then build, as for normal releases:

```powershell
.\gradlew.bat runDatagen
.\gradlew.bat build -PgameTestJavaVersion=21
```

`PerformanceGameTests` checks hash collisions, eviction, extreme coordinates, cache
scope cleanup and dimension isolation, seeded biome zoom and keyframe boundary equivalence.
Existing game tests also exercise
real chunk decoration, structures, foundations, and water effects.

The sampling comparison reproduces the old per-feature map and the shared cache over
24 identical 16x16 feature passes at varying surface heights. It logs both climate
sample counts and checks that sharing reduces evaluations while retaining biome values.
This is a controlled work-count comparison, not an FPS or whole-game memory benchmark.
In a Java 21 validation run, evaluations fell from 1,104 to 92 (about 92% fewer);
the exact counts depend on the test world's seeded biome zoom.

Data generation also runs `ReduxAnimationValidation`, exercising actual client model
binding, missing bones, repeated frames, replacement definitions, reload invalidation,
explicit cleanup and speed scaling without opening a game window. It does not change
generated assets.
It also checks rendered position and rotation at fixed progress points, retargets,
completion and independence between parts and animation types. Expected poses are fixed
values rather than calculations through a second copy of the interpolation code.
The threshold-query game test verifies early termination and filter
and count boundaries. `AnimationSyncGameTests` checks payload reuse across 32 simulated
recipients, wire-format round trips, reload invalidation, map isolation and cleanup.
The authored 32-animation snapshot encoded to 301,618 bytes in validation (about
295 KiB retained by the cache); all 32 simulated recipients reused those bytes. This
reduces serialization work and intermediate NBT allocation, not network traffic.

For an end-to-end comparison, use the same Java version, heap size, world seed, player
route, render/simulation distances, resource packs and optional mods on both revisions.
Record allocation rate and GC pauses with JFR, and compare frame times and retained heap
after the same exploration route. Do not infer whole-game gains from the sampling test.
