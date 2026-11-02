The imported structures use `minecraft-redux` resource IDs throughout their JSON and compressed NBT, including jigsaw names, pools, containers, trial spawners, vaults and entity drops. The assets are adapted for Minecraft 1.21.1.

| Structure | Generation |
| --- | --- |
| Piglin Donjon | `minecraft-redux:piglin_donjon`; bastion-compatible Nether biomes, spacing 80 chunks, separation 30, eight-chunk exclusion around Nether complexes. |
| Piglin Camp | `minecraft-redux:piglin_camp`; bastion-compatible Nether biomes, spacing 20 chunks, separation 10. Unavailable skeleton camps are excluded from this set. |
| Illager Camp | `minecraft-redux:illager_camp`; forests, taigas, savannas and plains, including their Redux counterparts. Caves, mushroom islands, rivers and beaches are excluded. Spacing 50 chunks, separation 32, ten-chunk village exclusion. |
| End Castle | `minecraft-redux:end_castle`; End concentric rings, preferring outer void biomes. |
| End Lighthouse | `minecraft-redux:end_lighthouse`; End City biomes, spacing 40 chunks, separation 22. |
| End Ships | `minecraft-redux:end_ship`; three standalone ship variants in the outer End, spacing 40 chunks with 25% candidate frequency. End Cities also use a rotated brigantine replacement at `minecraft:end_city/ship`, with vanilla Elytra and shulker data markers. |
| Nether Fortress | `minecraft:fortress`; uploaded jigsaw pools replace vanilla fortress generation in the existing Nether complexes set. The fortress ID, biome eligibility and monster spawn list are preserved. |
| Woodland Mansion | `minecraft-redux:illager_manor`; dark forest, Ancient Forest, Moonlight Grove/Valley, Mirage Isles and Lavender Forest. The generated woodland mansion set selects this replacement and retains Redux's existing rarity settings. Woodland explorer maps include it. The disabled vanilla mansion remains disabled. |

Remnants share a set with spacing 120 chunks, separation 30, 25% candidate frequency and a ten-chunk exclusion around villages. These settings make the entire collection super rare, rather than giving each variant its own placement set. The four enabled variants are:

- Bee Keeper: floral biomes, including Blooming Plateau/Valley and Moonlight Grove/Valley.
- Bunny Base: meadows and their Redux counterparts.
- Classic Village: oak-compatible forests and plains. Its uploaded roads, buildings and degradation processors form the ruined village.
- Taiga Castle: taigas and compatible authored Redux variants.

Biome collections include Redux equivalents from `redux/biome-tags.json` and matching former Terralith biome names that now exist locally. End collections use the project's dimension tags, and Nether structures use vanilla Nether structure biome tags; no external biome mod is required.

Missing Nova enchantment references in loot use suitable vanilla enchantments. Missing shared loot-modifier hooks are removed. Containers and decorated pots have themed local or vanilla loot replacements. Missing special potion/arrow tables and vault-key tables are supplied locally. Keys preserve the exact item ID, translated name and custom-model-data component required by the exported vaults. Nether Keep reward dependencies use fortress loot and bow equipment.

The source donjon and castle sizes exceeded vanilla 1.21.1's jigsaw depth limit; both use depth seven. Unsupported `liquid_settings` fields were removed. The Remnants salt was corrected to a signed 32-bit value. Two mansion library paths were corrected to their uploaded filenames, and two fake empty-template entries now use empty pool elements. Three Nether vault exports used a later data version but only 1.21.1-compatible vault data; their version stamps now match 1.21.1.

These absent template entries are excluded from their pools; the available alternatives remain enabled:

- Fortress: `bridge/mini_arena_3`, `inside/nether_fortress_inside_long_room4`.
- Donjon: `coloseum_part/deco_14`, `coloseum_part/deco_15`, `room/donjon_room_3x3x3_1`.
- End Castle: `bridge/bridge_a_4`, `bridge/bridge_b_4`, `house/house_8`, `tower/spiral2_curve_2`.
- Classic Village: `small_path_2`.

The Bridge Remnant's structure definition, start pool and NBT template are removed, along with its entries in the shared structure set and structure tag. The remaining four Remnants retain their shared rarity settings.

A reference audit of authored and generated resources, vanilla data, Java code, datagen inputs and compressed template NBT identified another 173 unused structure-related files. These were removed: 93 NBT templates, 22 loot tables, 36 biome collection tags, eight template pools, five processor lists, three configured features, three placed features, two obsolete structure definitions and one block tag. This includes disconnected mansion/fortress/End Castle pieces, unused Remnant variants and their exclusive loot, seasonal mage pools without templates, and the unused decoration and unsorted template collections. Shared resources, public structure grouping tags, village datagen inputs and saved-piece chorus compatibility remain available.

End Castle and End Lighthouse chorus decorations use `minecraft-redux:structure/chorus_plant`, a placed feature without biome-decoration modifiers. Jigsaw feature elements call `PlacedFeature.place`, which supplies no top-level biome feature; using vanilla's naturally scattered `minecraft:chorus_plant` placed feature here throws from `BiomeFilter` during chunk generation. The local variant reuses the vanilla configured chorus plant and grows at the connector position.

Structure starts already saved in a world retain their serialized pool elements. `StructureChorusCompatibilityMixin` changes the old vanilla chorus placed-feature reference to the safe local one when those pieces load, and subsequent saves persist the repaired ID. Existing castles therefore receive the fix without deleting chunks or changing natural chorus placement.

`StructureIntegrationGameTests` checks imported template and pool dependencies, natural biome eligibility, Remnants rarity, layout assembly over four seeds, actual chorus-feature placement for both End structures, vault-key component equality, and an End City ship's surviving Elytra frame and shulker guards. Pool validation also rejects biome filters on structure feature elements. Run `gradlew.bat runDatagen`, then `gradlew.bat runGameTest build` after changing these resources.
