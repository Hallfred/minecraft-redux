# Redux: structures, biome families, and acacia/jungle removal

Minecraft 1.21.1, Fabric API 0.116.17+1.21.1, Mojang mappings, Java 21.
This is a small update for the content-purge patch AFTER the palm DataGen repair.
It keeps the single existing DataGen entrypoint and the existing palm providers.

## Install

Extract this patch and open PowerShell in the extracted folder:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\Install-WorldgenRemovals.ps1 -Project 'C:\Projects\Minecraft Redux' -Apply
```

Omit `-Apply` for a dry run. The installer backs up replaced files under
`redux-worldgen-backups`, merges additions with your current removal lists, and
does not delete generated files or modify saves. Existing biome replacement
choices are retained if you already have a worldgen-removal configuration.
No Python installation is required.

Then, from your Redux project folder:

```powershell
.\gradlew.bat runDatagen --rerun-tasks
.\gradlew.bat clean build
.\gradlew.bat runClient
```

The clean build clears old processed resource copies under `build`; it does
not delete `src/main/generated` or your saves. Do not run the original,
superseded content-purge installer that added a second DataGen entrypoint.

## Removed structures

| Name | Structure ID |
| --- | --- |
| Trail ruins | `minecraft:trail_ruins` |
| Trial chambers | `minecraft:trial_chambers` |
| Igloo | `minecraft:igloo` |
| Woodland mansion | `minecraft:mansion` |
| Pillager outpost | `minecraft:pillager_outpost` |
| Ocean monument | `minecraft:monument` |
| Shipwreck, including beached variant | `minecraft:shipwreck`, `minecraft:shipwreck_beached` |

DataGen copies each original structure definition and clears its allowed biome
set. Structure IDs remain registered, while normal biome-based generation is
disabled. Their structure sets and registry references remain valid. Commands
that force-place structures are outside this normal-generation filter.

## Biome replacements

| Removed biome | Replacement |
| --- | --- |
| `minecraft:savanna` | `minecraft:plains` |
| `minecraft:savanna_plateau` | `minecraft:plains` |
| `minecraft:windswept_savanna` | `minecraft:windswept_hills` |
| `minecraft:jungle` | `minecraft:forest` |
| `minecraft:sparse_jungle` | `minecraft:forest` |
| `minecraft:bamboo_jungle` | `minecraft:forest` |
| `minecraft:dark_forest` | `minecraft:forest` |

Bamboo jungle is included as part of removing the jungle family and its trees.
Bamboo blocks/items themselves remain available. There are no additional dark
forest hill variants in Minecraft 1.21.1.

These replacements apply to vanilla multi-noise Overworld generation, including
normal, large-biome and amplified worlds. All original climate points are kept;
their selected biome holders change. The remapped search index is built once
per biome source, lazily after registry holders are available.

The original possible-biome catalogue remains available for feature ordering at
old/new chunk borders. It does not cause removed biomes to be sampled for new
chunks. Removed biome registry entries also remain valid for existing saves.
The Nether and End remain unchanged. Flat/single-biome worlds explicitly
configured to use a removed biome are not covered by the multi-noise hook.
Custom multi-noise sources need their configured replacement biomes to exist
in that source; an absent replacement produces a descriptive configuration error.

## Acacia and jungle families

The patch adds 40 block IDs and four boat-item IDs to your existing content
policy. They cover each family's logs, wood, stripped forms, planks, slabs,
stairs, fences/gates, doors/trapdoors, buttons/pressure plates, signs and hanging
signs (including wall blocks), saplings, potted saplings, leaves, boats and chest
boats. Block items are derived by the existing policy.

It also adds 30 vanilla recipe IDs to the explicit recipe-removal list. The
existing runtime recipe filter covers recipes with other IDs that produce
removed items. Shared recipes with surviving ingredients, such as sticks made
from other planks, remain available.

Creative entries, player use/placement, crafting, and loot use the existing
removal hooks. A new hook removes villager/wandering-trader offers whose input
or output requires removed items. Unrelated offers remain available. Previously
saved offers involving removed items are filtered too.

These configured tree features become `minecraft:no_op`:

- `minecraft:acacia`
- `minecraft:jungle_tree`
- `minecraft:jungle_tree_no_vine`
- `minecraft:mega_jungle_tree`
- `minecraft:jungle_bush`

This disables their natural tree generation and normal sapling-growth feature
paths without leaving dangling feature references.

Desert village templates also contain the removed wood. During generation,
`WorldGenRegion` replaces acacia/jungle block placements with corresponding oak
blocks, preserving compatible properties such as door facing, open state and
log axis. This covers surviving vanilla structures and other feature placement
through that worldgen region. It does not scan or rewrite existing terrain.

Dark oak wood, bamboo wood, other tree families, ordinary squid content, and
Redux palms remain available. Your previous Glow Squid removal is retained.

## Configure later

- `src/main/resources/redux/content-removal.json`: gameplay content lists.
- `src/main/resources/redux/worldgen-removal.json`: structures, biome replacement
  map, configured/placed feature IDs, and worldgen block replacements.

Biome entries map removed IDs to replacements, rather than being a bare list.
`configured_features` become no-op features; `placed_features` become inert
placements. Listed structure definitions must be available on the DataGen
classpath so their valid original settings can be retained.

After changes, regenerate data, clean-build, and restart. Keep all providers in
one DataGen entrypoint. Higher-priority datapacks can override generated structure
or feature resources; the runtime biome and wood-placement hooks still apply.

## Existing worlds and checks

Existing chunks, structures, trees, placed blocks and inventory stacks are not
deleted. Worldgen changes affect new generation; existing forbidden wood also
receives the gameplay restrictions when used/dropped/traded. Registry IDs remain
available for save loading and operator tools.

Check in a new creative test world first:

- Acacia/jungle blocks and boats should be absent from creative search; oak,
  dark oak, bamboo and palms should remain.
- The listed structures should not generate in new areas.
- New multi-noise terrain should use the replacement biomes.
- Desert villages should use oak replacements instead of removed wood.
- Wandering traders should not sell the removed saplings.
- Rerun DataGen and confirm palm models/worldgen JSONs remain present.

See `VALIDATION.txt` for completed automated checks. A full Redux client launch
and end-to-end world generation are still unverified.
