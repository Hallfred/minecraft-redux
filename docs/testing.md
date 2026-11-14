# Test scope

A test must protect observable behavior or a failure mode that can reach a player, a saved
world, a network peer, or an external datapack. Its expected result must survive a change
to the implementation that preserves that behavior.

- Prefer real commands, placement, crafting, item use, player ticks, serialization and wire
  encoding over inspecting the fields that those operations happen to use.
- Do not copy a content list, a configuration value, an algorithm, or a serialized helper
  field into an assertion. Avoid exact decoration counts, palette inventories, pool weights,
  class choices and cache object identities.
- Keep historical save fixtures when they exercise compatibility. Test whether they still
  load and work, rather than requiring a particular replacement class or intermediate ID.
- Test custom validation that prevents malformed external input from reaching runtime;
  do not retest a Mojang codec's range checks or enum lookup.
- Pair rejection/safety checks with a successful case. A placement that produces nothing
  must not make a support or enclosure test pass vacuously.
- Give procedural features room to vary. Optional biomes and buildings need not all occur
  in a fixed seed window. Large surveys and palette catalogues are investigations, not
  permanent promises about every future terrain or content revision.
- Do not add public production methods, diagnostic accessors or alternate code paths just
  to make assertions possible. Test fixtures belong in the test source set.

## Retained coverage

| Area | Behavior that justifies its tests |
| --- | --- |
| World loading and settings | Saved noise settings preserve terrain and biome results; existing chunks reopen; selected world types survive datapack dimension loading. |
| Geography | Generation is deterministic across threads, coordinate order and other world seeds. Datagen checks continents, climate direction, rivers and accessible strongholds. |
| Biome depth | Ordinary ground remains a surface biome after shaping and at high elevations; caves remain below it; deliberate rare discoveries still decorate. Negative cases disable discoveries through the public datapack setting. |
| Landscape placement | Actual generated borders retain supported vegetation; terrain cuts remove floating debris; terrain is independent of chunk order; foundational canyon materials are present. |
| Plants and trees | Waterlogged bamboo grows and drains correctly; dripleaf halves survive; vines attach to canopies; generated trees have connected wood, supported leaves and do not overwrite obstructions. |
| Springs | Successful water bodies have floors and banks; unsafe sites reject placement without partial excavation. |
| Biome interactions | Peat improves crop growth; nocturnal plants change actual block light; lightning transforms sand; penguins survive powder snow while a control animal freezes. |
| Crafting and drops | Registered material families craft and stonecut correctly; doors and double slabs do not duplicate or lose drops; ore respects substrate, tools and Silk Touch. |
| Food and fishing | Eating consumes items and queues healing through ordinary player ticks; hunger blocks healing; region and fallback fishing produce catches; cooking resolves the intended fish category. |
| Content removal | Recipes and loot remain filtered after reload; replacement blocks retain orientation and waterlogging; old biome sources decode and select surviving replacements. |
| Commands | Real completions and parsers reject removed targets; mixed tags preserve available members; parsed tags remain live during reload. |
| Villages and structures | Assembly connects roads/buildings, respects temple limits, preserves cellars and foundations, and keeps normal/abandoned variants separate. Containers roll usable loot and vaults have obtainable matching keys. End ships retain obtainable Elytra. |
| Entity behavior | Golem construction, hostile sensing, prey rules, egg hatching, hunting cooldowns, interrupted searches, spear cooldowns and jukebox response work through their runtime APIs. |
| Animation and network data | Playback supports tick-zero transitions and frozen poses; published inputs cannot be mutated externally; malformed data is rejected; real packets round-trip changed snapshots without stale data. |
| Performance-sensitive utilities | Threshold queries stop after enough matches; biome caches preserve native results and seeded zoom through reuse, collisions and eviction. No test requires a specific backing data structure. |

## Running checks

Run `./gradlew.bat runDatagen`, then `./gradlew.bat build`. The build includes the GameTests.
Datagen also validates resource dependencies and generates climate and biome maps in
`build/reports/continents/`; a GameTest need not repeat an asset inventory to prove it ran.
