# Content removal

`src/main/resources/redux/content-removal.json` controls unavailable entities,
blocks and items. Vanilla registry entries remain present so saved content can
still load. Block items and spawn eggs are derived automatically. `recipes` and
`loot_tables` are exception lists for IDs that need disabling independently of
their outputs or associated blocks/entities; normally these lists are empty.

Recipes are filtered once after registry tags bind, on initial load and every
datapack reload. Removed outputs are rejected, including block items and spawn
eggs. With `disable_recipes_using_removed_items` enabled, recipes are also rejected
when an ingredient has no surviving choices. Mixed tags retain their usable
alternatives. Explicit recipe IDs are filtered at this same point after decoding.

Loot-table replacement suppresses explicit tables and the conventional
`blocks/<id>` and `entities/<id>` tables derived from the policy. A separate output
filter removes unavailable items from other loot tables while preserving their
remaining drops. Neither recipes nor empty loot tables need generated overrides.
Datagen still emits removal tags and inert worldgen definitions.

Registry objects are resolved lazily on first use after mod initialization and
reused across datapack reloads. Worldgen block replacements likewise cache the
canonical block states, preserving compatible properties without registry lookups
on each placement. Changing either removal policy requires restarting the game
and regenerating data for changes that affect generated tags or worldgen.

Biome spawn removal, the guard against adding new removed entities, creative-tab
hiding, trade/use restrictions, and targeted block-transformation hooks remain in
place. Existing saved entities are preserved.

Command-facing lookups hide unavailable items (including derived block items and
spawn eggs), blocks, entities, biomes, structures and disabled feature IDs.
Completions for `/locate`, `/give`, `/setblock`, `/summon` and registry-backed
placement arguments use these filtered lookups on both logical sides; manually
typing a removed ID is rejected. Structure suggestions also exclude definitions
with no eligible biomes. Mixed tags expose only surviving members, and tags with
no usable members disappear from completions. `/locate` rejects those tags before
starting a search. Tag views remain live while datapack reloads bind their members,
so function commands can still be parsed before tag binding finishes.

These are command views, not registry deletions. Data loading and world registries
retain compatibility entries and original tag membership for existing saves;
existing chunks and saved entities are not rewritten by command filtering.

Run `gradlew.bat runDatagen`, then `gradlew.bat runGameTest build` after changes.
`ContentRemovalGameTests` covers recipe outputs and ingredient tags, mixed loot,
worldgen replacement properties, and datapack reloads.
`CommandVisibilityGameTests` covers real command completions, manually typed IDs,
mixed and removed-only tags, tag binding during reload and registry preservation.
