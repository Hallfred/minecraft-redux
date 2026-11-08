# Content and lifecycle ownership

Each domain owns its meaning once. Registration, resource generation and presentation consume that definition.

| Domain | Definition | Consumers |
| --- | --- | --- |
| Woods | `WoodContent`, `WoodSet`, `TreeContent` | Registry handles, material tags, textures, recipes, drops, rendering, composting and flammability |
| Biome ecology | `redux/biome-tags.json` | Biome tag generation and spawn selectors |
| Fishing | `FoodCatalog.Region` and `Catch` | Regional loot tables and the almanac |
| Imported recipes | `FoodCatalog.RecipeDefinition` | Recipes and their explicit unlock advancements |
| Structures | `StructureProfiles`, `redux/structure-piece-roles.json` | Terrain acceptance, decoration reservations and village processors |
| Animation | `AnimationController`, `AnimatedEntity` policies | Pose transitions, synchronized timing and client playback |

Add a wood by declaring a tree profile, asset source, uploaded texture mappings and fallback outputs in `WoodContent`. Existing registry aliases in `ReduxBlocks` retain saved-world identities. `TreeContent.Profile` chooses a tree's block behavior; its asset source independently chooses simple models or the imported Oak template adapter. Shape material categories are paired once in `WoodSet.Shape`. Providers retain their output-specific model, recipe and drop implementations.

Fishing regions explicitly name item IDs, optional species loot tables, weights and optional biome restrictions. The almanac never inspects loot-table layout or guesses item identities from filenames. Imported recipe JSON remains authored data, paired with an explicit unlock criterion. Food asset ownership is declared as `authored` or `generated` in the catalog.

Structure profiles use complete namespaced IDs. Uploaded Redux village templates declare roles explicitly; datagen rejects templates without roles. Vanilla village paths are interpreted by one compatibility adapter for vanilla and saved pieces. The same piece resolver distinguishes projected roads from rigid plots in both terrain checking and decoration protection. Changing a template path requires updating its role declaration. Terrain sampling remains bounded, and accepted layouts are still assembled once.

Landscape configurations use one `stage`: `terrain`, `pools` or `vegetation`. Old boolean configurations still decode, but conflicting flags are rejected. New codec output writes only the stage.

`AnimationController` owns playback states and exclusive-channel interruption. Auxiliary channels can remain independent. `AnimatedEntity` supplies shared server timing and pose selection, with hooks for Copper Golem freezing and statue recovery. Tuff Golem retains its transition-dependent selection. Playback uses an explicit started state, so tick zero is valid. Common entity code selects a catalog from its logical side; render code explicitly uses the client catalog.

Published animation channels copy their arrays; keyframe vectors are stored as immutable scalar components. Model bindings take one private array copy when binding, preserving allocation-free interpolation. Resource reloads continue publishing complete snapshots and invalidating bindings and encoded payloads.

Bootstrap invokes registration adapters directly. Actual runtime events, including entity spawning, particles and creative entries, retain their event behavior. Deferred and immediate entity builders both use `EntityTypeRegistration` to scope the data-fixer flag to the actual build operation.

Structure searches return a read-only completion stage: a match completes with its location, exhaustion with null, and timeout or failure with an exception. Call `Search.cancel()` to cancel; cancellation is marshalled to the server thread and recorded by the underlying future. Each pending chunk owns an idempotent ticket lease, closed before terminal results are published. Persistent map requests retain their existing saved format and resume-on-restart behavior.

# Generated resources

`ResourceContributions` records the provider that owns each output. Models, recipes, loot tables and binary assets have one owner, even when duplicate bytes would agree. Tags and translations compose; incompatible translations report both owners. Authored tag contributions are merged centrally. Authored/generated overlap for exclusive resources is rejected.

`runDatagen` also runs the advancement generator. `verifyAdvancements` checks its outputs without writing, including obsolete files. CI checks these generated advancement resources as well as `src/main/generated`.

The compact `redux/datagen-inputs.json` manifest fingerprints sorted file paths and content for authored resources, common Java sources, datagen Java sources and generator/build scripts. This detects additions and deletions as well as edited values. Text line endings are normalized across Windows and Linux. The existing `verifyGeneratedTags` task name is retained, but it now verifies the complete input manifest.

Run these as separate invocations because datagen itself needs processed resources:

```powershell
.\gradlew.bat runDatagen
.\gradlew.bat runGameTest build
```

Gradle downloads and caches the pinned Node.js 24.22.1 runtime in `.gradle/nodejs` for advancement generation and verification. No global Node.js installation or PATH changes are required; the first run needs network access, and `clean` keeps the runtime cache. Dependency verification pins the downloaded archives. CI additionally exercises the advertised Java 21 game runtime; the build toolchain uses Java 25.
