# Redux content-removal DataGen

Minecraft 1.21.1 / Fabric / official Mojang mappings / Java 21.
This patch adds new files and three metadata entries. It does not replace your
existing Redux classes, Friends & Foes module, build files, or existing DataGen
providers. No Python installation is needed.

## Install with PowerShell

Extract this small patch somewhere outside your project, for example:

`C:\Downloads\Redux-Content-Purge`

Open PowerShell in that extracted folder. Preview the installation:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\Install-ReduxContentPurge.ps1 -Project 'C:\Projects\Minecraft Redux'
```

Then install it:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\Install-ReduxContentPurge.ps1 -Project 'C:\Projects\Minecraft Redux' -Apply
```

The installer copies the new `src` files, merges entrypoints and the new mixin
configuration into your existing `fabric.mod.json`, and backs up replaced files
under `redux-purge-backups`. It preserves unrelated metadata and an existing
`content-removal.json`. Re-running it does not duplicate registrations.

From your Redux project folder, run:

```powershell
.\gradlew.bat runDatagen
.\gradlew.bat build
.\gradlew.bat runClient
```

The existing Fabric DataGen configuration writes to `src/main/generated` and
includes those generated resources in the mod. Commit the new source files and
the generated resource files, following your usual DataGen workflow.

## Choose removed content

Edit this one file in your project:

`src/main/resources/redux/content-removal.json`

The included defaults are:

```json
{
  "entities": ["minecraft:glow_squid", "minecraft:glow_item_frame"],
  "items": ["minecraft:glow_ink_sac", "minecraft:glow_item_frame"],
  "blocks": [],
  "recipes": ["minecraft:glow_item_frame"],
  "loot_tables": ["minecraft:entities/glow_squid"],
  "disable_recipes_using_removed_items": true
}
```

Use full registry/resource IDs, not translated names. Modded IDs are supported.
For example, adding `minecraft:stone` to `blocks` hides its item, blocks player
placement/use, filters recipes producing it, and empties its normal block loot
table. This does not rewrite terrain containing stone.

After editing the list, run `runDatagen`, rebuild, and restart Minecraft.
This is a build-time resource file, not a live file under the game's `config`
folder. `/reload` reapplies the already-built policy to recipes and loot; it
does not reread changes made in the source checkout.

Entities automatically contribute their spawn eggs. Blocks automatically
contribute their block items. Normal `entities/<id>` and `blocks/<id>` loot
table IDs are derived too. Use `loot_tables` for additional or nonstandard IDs.
The explicit Glow Squid loot-table entry is retained as a readable example.

## What happens in gameplay

| Content | Enforcement |
| --- | --- |
| Entities | Removed from biome spawn lists; new entity additions rejected, including summons, spawn eggs, spawners and worldgen entities |
| Items | Hidden from creative tabs/search; player use blocked; removed from loot-table outputs |
| Blocks | Block items receive the item rules; player placement and right-click interaction blocked; normal block loot emptied |
| Recipes | Explicit recipe IDs removed; recipes producing removed items/blocks also removed |
| Recipe inputs | When enabled, a recipe is removed if a required ingredient has no surviving option; mixed alternatives remain usable |
| Loot tables | Listed/derived tables become empty; unrelated tables retain their other drops |

Glow lichen, normal squids, normal ink sacs, normal item frames, and your
replacement ordinary-squid model are preserved. Glow ink from an old inventory
cannot be used to make signs glow.

## DataGen outputs

- Disabled overrides under `data/<namespace>/recipe/<id>.json`, using a false
  Fabric resource condition. The original recipe is retained when available;
  missing datapack-only recipes use a valid condition-disabled carrier.
- Empty tables under `data/<namespace>/loot_table/<path>.json`.
- Reference tags `minecraft-redux:removed` for `entity_type`, `item`, and `block`.
  They record the effective list; adding entries to those generated tags alone
  does not change the policy. Edit the source list instead.

Generated paths use Minecraft 1.21.1's singular `recipe`, `loot_table`, `item`,
and `entity_type` directory names. The provider has its own cache identity;
normal DataGen cleans up its stale generated outputs after subsequent list
changes. Do not move its generated overrides into handwritten resources.

## Scope

DataGen cannot unregister vanilla Java entities, items, or blocks. Registry IDs
remain available for save compatibility and operator tools. `/give` can still
create removed items and `/setblock` can still place removed blocks.

Existing saved mobs, item frames, inventory stacks, placed blocks, and glowing
signs are preserved. Their relevant future drops/crafting/use are filtered.
This patch does not delete world data, scrub inventories, edit textures, remove
vanilla class files, rewrite terrain/structures, or filter villager trades.
Blocks that generate naturally need a matching worldgen change if you also
want to remove them from terrain. Nonstandard recipes that hide their output
or ingredients behind custom code should be listed explicitly by recipe ID.

The current defaults close the ordinary Glow Squid/glow-ink/glow-frame gameplay
paths. Additional content families can have other acquisition or use paths
that need corresponding hooks, such as trades or worldgen.

## Manual installation instead

Merge the patch's `src` folder into your project. If you already have a removal
list, retain it. In your existing `src/main/resources/fabric.mod.json`:

1. Append `com.haugen.redux.content.ReduxContentPurge` to `entrypoints.main`.
2. Append `com.haugen.redux.datagen.ReduxContentPurgeDataGenerator` to
   `entrypoints.fabric-datagen`.
3. Append `minecraft-redux.purge.mixins.json` to `mixins`.

Keep all existing entries. These new DataGen classes belong in `src/main/java`
even if your older providers still live in `src/client/java`.

## Quick in-game check

Use a creative test world after rebuilding:

- Search creative inventory for glow ink, glow item frames and Glow Squid eggs:
  none should appear. Normal squid eggs, ink and glow lichen should still appear.
- `/summon minecraft:glow_squid ~ ~ ~` should fail to add the entity;
  `/summon minecraft:squid ~ ~ ~` should work.
- `/recipe give @s minecraft:glow_item_frame` should report it unavailable.
- Glow item frames should not craft. Glow ink obtained via `/give` should not
  make a sign glow.
- Repeat the recipe/loot checks after `/reload`.

See `VALIDATION.txt` for completed checks and their limits.
