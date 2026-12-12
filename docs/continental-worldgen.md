# Continental world generation

New Normal worlds use `minecraft-redux:continents_overworld` noise settings. The generator
remains Minecraft's `NoiseBasedChunkGenerator` and requires no terrain mod.

## Architecture

`ContinentalModel` is a deterministic function of seed, settings and block coordinates.
An infinite lattice of seeded, differently sized landmasses supplies ownership and local
latitude. Warped coasts, shear, offshore islands and inland depressions break up their outlines.
Temperature increases toward positive Z (south) within each continent; the gradient resets
across the intervening ocean. Separate large humidity fields and continent traits provide
regional identity. Winding mountain belts influence erosion, ridges and local cooling.
Two meandering river corridors per continent cut valleys through to both coasts. Their
aquifer mask selects the global sea-level water surface, keeping channels wet and open above it.

`ContinentalTerrainData` copies the existing Redux density graph into a separate namespace,
replacing its continentalness, temperature, vegetation, erosion and ridge inputs. This includes
references inside terrain splines, not just the router's biome sampling fields. Existing caves,
aquifers, ore generation, surface rules and biome-dependent landscape features remain in use.
The climate points in Redux's existing multi-noise biome source select the surface and cave
biomes, including Redux's custom biomes and their intermediate vanilla neighbors.

Normal uses the `minecraft-redux:continental` climate palette. Edit
`data/minecraft-redux/worldgen/multi_noise_biome_source_parameter_list/continental.json`
to tune biome placement.
New Normal worlds save a reference to the palette, so edits affect their
future chunks. Earlier saves that store their climate cells inline continue to use them.

`SurfaceClimate` corrects coordinate-based multi-noise queries to use depth below the shaped
terrain. It batches quart-column heights through Minecraft's seeded `NoiseChunk` interpolator,
then applies `LandscapeHeight`, the same pure landform targets used by terrain writes. The
terrain density graph is unchanged. Bounded caches and a conservative footprint for biome
zoom keep the result independent of chunk order without loading chunks or inspecting neighbors.
Generation, biome location queries and structure checks therefore use the same corrected field.
Outside discovery patches, the upper 12 blocks use the surface climate palette. This eligibility
rule prevents broad cave climate boxes from winning nearest-match selection even at depth zero.
It measures cover below the modeled terrain, so high-altitude caves remain possible.

Surface biome selection checks nearby coverage before accepting a narrow inland patch. A
neighbor with broader coverage can absorb a thin strip. After smoothing, an inland patch
smaller than 400 square blocks at default settings joins the established neighboring biome
with the most shared edges when one is available. Rivers, oceans, beaches and coastal
cliffs keep their own boundaries. The same protection applies to rare islands and selected
landmarks and narrow biome belts, including Valley Clearing, Birch Taiga and Lichen Woodlands.
A datapack can protect its own biomes with `#minecraft-redux:preserve_surface_biome_shape`.
Brushland separates dry and green regions where they meet, and groves provide a wooded
transition between snowy and green regions. Terrain shaping and decoration use the same
surface selection.

Shallow oceans retain the adjacent continent's latitude. Beyond the continental shelf,
marine biome selection blends toward a broad, seed-dependent temperature field so cold,
temperate and lukewarm deep waters have room between frozen and warm regions. Beaches,
coastal cliffs and rare islands keep their original climate selection.

New preset palettes reserve Tropical Basin for humid lowlands. Jungle, Sparse Jungle and
Mangrove Swamp cover more of the warm regions, alongside the remaining Redux biomes.
Older continental worlds with the original broad Basin palette use biomes already present
in their saved palette to fill unsuitable Basin terrain.
Glacial Chasm favors cold inland lowlands, Sandstone Valley favors dry hot lowlands, and
Desert Oasis favors humid margins of hot regions. Outside those climates the generator
chooses the closest suitable biome from the same palette, including in older continental saves.

Biome-local landforms finish during the surface stage, before neighboring chunks can place
trees or plants. Their ecological boundaries use a stable surface climate projection and a
two-dimensional distance field, rather than sampling cave biomes at the changing ground
height or blending along four rays. This prevents tall walls at narrow biome boundaries and
vegetation suspended over later terrain cuts. Heightmaps are rebuilt before decoration.
Each noise generator caches up to 512 terrain plans keyed by the ordered list of
surface biomes in the chunk. Keep all terrain feature ordering in biome generation
steps. The surface pass executes the configured features directly and ignores
placement modifiers. Terrain entries use only the vanilla biome filter for decoration.

Decoration and pools use the actual corrected biome, including deliberate rare cave discoveries.
For landscape decoration, place `minecraft-redux:landscape_surface` before
`minecraft:biome`. It yields one ground position per column in X-major order.
Set `center` to `true` for pools and ancient oaks to draw one position in the central
8×8 area. Terracotta disks use `minecraft-redux:disk_layers` after any horizontal
offset and before the biome filter. The inclusive `min_y` and `max_y` delimit disk
centers at the given `spacing`. Use this modifier only for disks replacing solid
terrain because layers above the highest occupied section can be skipped.

Decoration features shared by biomes need a consistent order across the Continental
palette. The oasis tree feature is appended through the same Fabric biome modification
in Desert and Sandstone Valley. Mixing an early biome-file entry with a
late runtime addition can create a cycle through other shared vegetation features.
Vanilla surface predicates inherit Redux variants from the biome catalog; explicit Redux
surfaces override those defaults. Glacial Chasm/Frozen Cliffs supply ice and snow foundations,
and Sandstone Valley supplies deep sandstone faces with occasional wet accents.

`ContinentalRandomStateMixin` binds the serializable density fields to one shared model before
Minecraft wires its seeded noise graph. The climate sampler, height queries, chunk filling,
structure checks and spawn search consequently use the same geography. Small thread-local
coordinate caches accelerate repeated height/climate queries without sharing mutable RNGs.
The continent ownership search uses the reserved ocean corridors to rule out neighboring
coastlines before evaluating their shape. Boundary queries visit nearby biome cores in distance
order, which bounds the work needed to find an eligible region or transition.

## Structures

Only continental worlds replace the stronghold set's finite concentric rings with a runtime
`RandomSpreadStructurePlacement` subclass. Each continent selects a northern mainland site.
Candidate selection, structure generation, vanilla locating and Eyes of Ender use the same
placement. This also works with Redux's asynchronous locate implementation. Stronghold biome
eligibility retains its existing Overworld biome tag, including underground biomes.
The existing dry-terrain safeguard may move the complete layout upward to avoid aquifers.

Villages require mild or warm mainland lowlands. Illager manors require temperate, humid
mainland, and retain their existing forest biome restrictions and rare spacing. Ancient cities
require southern mountain belts as well as their original underground biome restrictions and
rare spacing. Other structures retain their biome tags and existing terrain checks.

## Tuning

Override the selected noise settings through a datapack. Add a `settings` object to
`noise_router.temperature`, whose type is `minecraft-redux:continental`:

```json
{
  "type": "minecraft-redux:continental",
  "field": "temperature",
  "settings": {
    "width": 8000,
    "length": 10000,
    "ocean_gap": 2000,
    "climate_scale": 1800,
    "humidity_scale": 1500,
    "exposed_cave_spacing": 1536,
    "exposed_cave_chance": 0.125,
    "exposed_cave_radius": 96,
    "surface_biome_smoothing": 40
  }
}
```

This one settings object controls every field and structure placement in that generator.
Widths/lengths describe nominal major mainland dimensions. Seeded size variation, distorted
coasts and diagonal crossings change measured coast-to-coast distances; `ocean_gap` is a layout
parameter rather than a strict water-width guarantee. Mainland masks reserve connected ocean
corridors, with smaller islands allowed offshore. Humidity and climate scales are measured in
blocks. The surface biome smoothing radius is measured in
blocks, defaults to 40 and also governs the minimum inland patch area. A value of zero disables
absorption, transition placement and the adjustment to older Tropical Basin palettes.
These rules apply when generating new chunks.

Exposed cave discoveries use a seeded cell layout: by default one potential site per 1,536-block
cell, with a 12.5% chance of a site and a nominal 96-block radius. These are not a 12.5% surface
coverage rate. The cave climate must also be suitable, the location must be dry mainland,
and the patch blends into surrounding surface biomes. Its influence fades within 12 blocks
above ground and rejoins ordinary cave depth below the discovery. Sites close to the build-height
ceiling are excluded. Set `exposed_cave_chance` to zero to disable these deliberate surface
patches; ordinary cave mouths produced by carvers can still expose underground terrain.

The early rarity regression found seven discovery-core samples among 28,786 mainland samples
on seed 1; that is a bounded sample, not a promised coverage rate for every seed. Discovery
biomes receive their own decoration, and crystal/ice/sandstone cave foundations can treat
their exposed ground. Genuine high-altitude cave walls are no longer excluded by a Y128 cap.

Badlands fills the former Calanchi climate cells, Marble Cliffs fills the former Wooded
Marble Cliffs cells, and Taiga fills the former Rocky Shrubland cells. The dry Shrubland
uses grassy scrub over sandstone bluffs. Sulfur Crags has terracotta terraces, banded
sulfur pinnacles and broad mineral pools fed by magma-heated potent sulfur geysers. Ordinary
and Mushroom Caves use terrain-relative depth and add exposed strata and underground vegetation.

## Compatibility and 1.21.1 constraints

Saved worlds retain their serialized biome source and noise-setting key. The legacy
`minecraft:overworld` settings are retained. Nether, End,
Superflat, Single Biome and Debug generators are unaffected. Converting an existing world by
changing its noise-setting key is not seamless: generated chunks cannot be reshaped and
there may be sharp terrain transitions. Minecraft's ordinary blending still operates where
Minecraft supplies blending data; it does not migrate arbitrary same-version terrain changes.
Saves referencing removed Redux noise-setting keys still need those resources to load.
Terrain, climate and decoration updates take effect in newly generated chunks.

Vanilla density functions have no continent identity or world seed interface. The custom
density codec and the narrow RandomState binding hook provide those capabilities. The biome
source receives their results through its existing seeded climate sampler. Density graph
copies preserve the versioned activation boundary without changing legacy settings.

This is an initial geographical implementation. Landmasses retain a broadly oval envelope
and a coarse underlying lattice. Rivers are deterministic drainage corridors at a common
water level, not a simulated watershed network; tributaries and flowing elevation profiles
are future refinements. Inland lakes currently use existing shallow ocean/shore climate
cells. Cooling follows modeled mountain elevation, rather than a costly exact surface scan.
Rare biomes and optional structures need not exist on every continent. Custom datapacks
that remove eligible biomes or change stronghold rules can invalidate its candidate.
Climate depth follows the noise surface and shared landform targets; it is not recomputed for
player construction, tree canopies, structure foundations or every later small feature write.
The height field and biome grid have quart resolution. Very narrow depressions between height
samples can still borrow a neighboring underground biome through Minecraft's seeded biome zoom.
Carvers may legitimately open a cave to the surface. This does not force caves below a global Y.

## Validation

Run `./gradlew runDatagen`, then `./gradlew build` (which includes `runGameTest`).
Datagen validates three seeds (`1`, `8675309`, `-2026`) against the actual registered biome
source and density graph, checks real land/ocean columns, water-filled open river channels, mountain/lowland height transects,
separated mainland masks, and stronghold generation on nine
continents per seed, checks climate direction and spawn preference, and checks that every
Redux surface biome remains in the climate palette. Maps report observed biome coverage;
rare regional biomes can be absent from the sample. It also checks deterministic
recomputation independently of coordinate-cache state.

Run `./gradlew runDatagen -PcontinentalSurvey=true` to generate the same 512Ã—512
survey that CI runs. It writes maps and biome inventories to `build/reports/continents/`.

* `climate-SEED.png`: north is up; blue water, purple/blue cold land, green temperate land,
  orange/red hot land. Darker land marks mountain belts. Bright blue lines mark river corridors.
* `biomes-SEED.png`: stable colors distinguish biome registry IDs.
* `biomes-SEED.txt`: biome inventory for the mapped region.
* `regions-normal-SEED.txt`: mean inland biome run length at 32-block spacing, small
  four-connected biome components sampled at 4-block resolution, and selected climate and
  transition contacts. Components touching a sampling-window boundary, lake, coast or river
  margin are excluded from the small-patch counts.

Each 512-pixel map covers 32,768 blocks per side, centered on the origin, at 64 blocks per
pixel. These are sampled geography/biome maps, not screenshots or exact surface-height maps.
