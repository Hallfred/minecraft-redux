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
place. Existing saved entities are preserved. This system does not universally
prevent commands from creating unavailable content.

Run `gradlew.bat runDatagen`, then `gradlew.bat runGameTest build` after changes.
`ContentRemovalGameTests` covers recipe outputs and ingredient tags, mixed loot,
worldgen replacement properties, and datapack reloads.
