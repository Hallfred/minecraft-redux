# Continental world generation

New Normal, Large Biomes and Amplified worlds use `minecraft-redux:continents_overworld`,
`continents_large_biomes` and `continents_amplified` noise settings. The generator remains
Minecraft's `NoiseBasedChunkGenerator`; no terrain mod is required.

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

Biome-local landforms finish during the surface stage, before neighboring chunks can place
trees or plants. Their ecological boundaries use a stable surface climate projection and a
two-dimensional distance field, rather than sampling cave biomes at the changing ground
height or blending along four rays. This prevents tall walls at narrow biome boundaries and
vegetation suspended over later terrain cuts. Heightmaps are rebuilt before decoration.
Vanilla surface predicates inherit Redux variants from the biome catalog; explicit Redux
surfaces override those defaults. Glacial Chasm/Frozen Cliffs supply ice and snow foundations,
and Sandstone Valley supplies deep sandstone faces with occasional wet accents.

`ContinentalRandomStateMixin` binds the serializable density fields to one shared model before
Minecraft wires its seeded noise graph. The climate sampler, height queries, chunk filling,
structure checks and spawn search consequently use the same geography. Small thread-local
coordinate caches accelerate repeated height/climate queries without sharing mutable RNGs.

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
    "humidity_scale": 1500
  }
}
```

This one settings object controls every field and structure placement in that generator.
Widths/lengths describe nominal major mainland dimensions. Seeded size variation, distorted
coasts and diagonal crossings change measured coast-to-coast distances; `ocean_gap` is a layout
parameter rather than a strict water-width guarantee. Mainland masks reserve connected ocean
corridors, with smaller islands allowed offshore. Humidity/climate scales are measured in blocks. Smaller scales
increase regional variation. Keep a world's configuration unchanged once exploration begins.

## Compatibility and 1.21.1 constraints

Saved worlds retain their serialized biome source and noise-setting key. The legacy
`minecraft:overworld`, `large_biomes` and `amplified` settings are retained. Nether, End,
Superflat, Single Biome and Debug generators are unaffected. Converting an existing world by
changing its noise-setting key is not seamless: generated chunks cannot be reshaped and
there may be sharp terrain transitions. Minecraft's ordinary blending still operates where
Minecraft supplies blending data; it does not migrate arbitrary same-version terrain changes.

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
Amplified retains its terrain character and is inherently less traversable.

## Validation

Run `./gradlew runDatagen`, then `./gradlew build` (which includes `runGameTest`).
Datagen validates three seeds (`1`, `8675309`, `-2026`) against the actual registered biome
source and density graph, checks real land/ocean columns, water-filled open river channels, mountain/lowland height transects,
separated mainland masks, and stronghold generation on nine
continents per seed, checks climate direction and spawn preference, and checks that every
Redux surface biome remains in the climate palette. Maps report observed biome coverage;
rare regional biomes can be absent from the sample. It also checks deterministic
recomputation independently of coordinate-cache state.

Maps and biome inventories are written to `build/reports/continents/`:

* `climate-SEED.png`: north is up; blue water, purple/blue cold land, green temperate land,
  orange/red hot land. Darker land marks mountain belts. Bright blue lines mark river corridors.
* `biomes-SEED.png`: stable colors distinguish biome registry IDs.
* `biomes-SEED.txt`: biome inventory for the mapped region.

Each 512-pixel map covers 32,768 blocks per side, centered on the origin, at 64 blocks per
pixel. These are sampled geography/biome maps, not screenshots or exact surface-height maps.
