# Surface cave biome investigation

Investigated the continental world-generation working tree on Fabric 1.21.1, 2026-11-14. The measurements below document the original defect before the depth correction.

The subsequent fix uses a terrain-relative depth field shared by all coordinate biome queries, with cached vanilla noise heights and the same landform formulas as terrain generation. The three affected wetland fixtures now retain their surface biomes, flower filters and underground cave layers; the Amplified height-ceiling fixture also passes. Deliberately rare, seeded cave discovery patches replace uncontrolled exposure from large terrain cuts. See [the implementation and tuning notes](continental-worldgen.md) for the current behavior and parameters. The diagnostics now report corrected coordinate queries; the column profile retains both raw terrain depth and corrected biome depth.

Height correction alone was insufficient: seed 8675309 at X768, Z-2304 selected Lush Caves at the Y234 surface even with depth zero. Other climate coordinates made the broad cave box closer than any surface box. The repair therefore uses surface climate cells in the upper 12 blocks of modeled cover, unless the seeded discovery lift makes cave selection eligible. The same restricted surface projection supplies landscape shaping and diagnostic maps. This protects ordinary highlands while retaining caves at high absolute elevations.

## Validation after the fix

The matching 286-chunk survey follows the same initially dry columns through NOISE and SURFACE:

| Seed | Columns | Surface cave positions before fix | Surface cave positions after fix | Newly exposed by shaping after fix |
| --- | ---: | ---: | ---: | ---: |
| 1 | 25,407 | 257 | 1 | 0 |
| 8675309 | 21,349 | 849 | 0 | 0 |
| -2026 | 20,628 | 94 | 0 | 0 |
| Total | 67,384 | **1,200 (1.78%)** | **1 (0.0015%)** | **0** |

The remaining column is seed 1 at X15, Z1537, ground Y117, with a sampled quart-floor estimate of Y132. It is outside a deliberate discovery and already present at NOISE. It records the remaining height-grid/biome-zoom resolution limit rather than exposure added by a landscape cut. Existing chunks are not rewritten by this repair.

This central-continent survey did not intersect a deliberate discovery. A separate bounded seed-1 regression found seven cave discovery-core samples among 28,786 mainland samples. Its Ice Caves example at X11648, Z-14976 generates identifying ice visible from the sky. The three lowered-wetland regressions keep their surface biomes and flower eligibility across all 256 columns per fixture, while retaining cave biomes below them. The Normal depth-zero Lush Caves and Amplified build-height fixtures also retain surface biomes.

The final build passed all 200 standard GameTests plus the optional surface-survey test: 201 required tests in total. Datagen validation passed beforehand, and a resource audit found no active references to the four retired biome IDs across 3,326 JSON resources. All 15 exclusive feature files are absent from the packaged JAR.

## Main finding

The most severe examples are a mismatch between the final ground height and the previously assigned three-dimensional biome grid. Minecraft assigns biomes before Redux's landscape pass. That pass can lower high ground by 40-50 blocks, while the biome grid and climate depth remain tied to the original noise terrain. The result is an ordinary outdoor landscape occupying what the biome source still considers underground.

This produces entire affected chunks, rather than only occasional cave mouths. It also affects vanilla Lush and Dripstone Caves. The recently restored custom cave cells widen the variety of possible results, but are not required to reproduce the problem.

![Measured biome and terrain profile](assets/surface-cave-profile.svg)

## Reproduction at the screenshot location

Seed `-1845339229783804515`, Normal preset, X=1016, Z=3312:

- The noise-stage ground is **Y132** and the ground biome is Bamboo Wetlands.
- Landscape shaping lowers the ground to **Y87**.
- The unchanged, zoomed biome grid assigns Underground Jungle through **Y119**. At Y112, its sampled depth is about **0.1485**, despite that biome's configured minimum depth being 0.225.
- Across the whole containing chunk, the surface-stage ground ranges from Y82 to Y96. **All 256 columns** have Underground Jungle near the ground, including 16 blocks above it. This persists through carvers and full decoration.
- Final exposed ground includes **47 moss columns and 4 muddy-mangrove-root columns** alongside the intended peat and mud. The cave floor features can decorate this outdoor landscape.
- Minecraft's actual biome filter rejects `swamp/orchid/flowers` at **all 256** ground positions. Other components, such as Redux's landscape components, consult the separate depth-zero surface query and can continue to generate. This explains the mixed surface and cave identity.

Two independent Bamboo Wetlands samples reproduce the same complete conversion to vanilla Dripstone Caves: seed 1 at chunk (-504,72), and seed 8675309 at chunk (60,60). A seed -2026 sample retains Bamboo Wetlands throughout, demonstrating that the effect depends on terrain, climate and biome boundaries rather than a universal conversion rule.

## Why selection permits it

`continental/.../overworld/depth` is a vertical gradient plus the terrain offset, not a measurement of roof cover. Within the ordinary unclamped height range it is approximately:

`depth = 1 - Y / 128 + offset(X,Z)`

Consequently, lowering the ground by 45 blocks increases its climate depth by roughly **0.352**. The climate sampler has no knowledge that the blocks above the new ground were removed by a later feature.

There is a second amplification: multi-noise biome selection uses the nearest climate box. Configured ranges are not hard eligibility gates. A candidate's fitness is the sum of squared distances in temperature, humidity, continentalness, erosion, depth and weirdness, plus its squared offset penalty.

All **1,895 surface entries** in the authored presets use depth `[-0.005,0]`. Many cave entries cover broad intervals in the other dimensions. Where the other climate coordinates fit both candidates, Underground Jungle with minimum depth 0.225 and offset 0.035 can beat a depth-zero surface candidate around depth **0.1152**. Therefore simply reading its minimum depth overstates how far underground it starts.

The geological and biome pipelines then diverge:

1. The BIOMES stage assigns the vertical biome grid using the original sampler.
2. Noise and surface rules generate terrain using that field.
3. `LandscapeTerrain.build` selects the intended surface biome at depth zero and reshapes the land during SURFACE.
4. `LandscapeBiomes.surfaceQuery` keeps the intended two-dimensional surface ecology stable, but does not update the stored biome grid.
5. Carvers and decoration operate on that combination of reshaped blocks and older vertical biome boundaries.

Wetland channels and Calanchi's flattening can expose much deeper layers than small soil coatings. Ordinary noise caves and carvers can also expose cave biomes naturally; they are a separate, generally smaller source in Normal terrain.

## Measurements

These are reproducible samples, not estimates for every seed or an entire infinite world. No biome source or terrain generator was substituted. The broad noise scan uses the real multi-noise source without biome zoom; the chunk surveys use the seeded biome zoom and actual chunk statuses.

An initial scan sampled 256-block intervals around the origin continent on seeds 1, 8675309 and -2026, before landscape shaping. It counted dry ground with OCEAN_FLOOR_WG at or above Y64:

| Preset | Dry sample columns | Cave biome near ground | Rate |
| --- | ---: | ---: | ---: |
| Normal | 2,502 | 7 | 0.28% |
| Large Biomes | 2,510 | 10 | 0.40% |
| Amplified | 2,364 | 123 | 5.20% |

Amplified has a substantial additional mismatch before the landscape pass. Its expanded terrain offsets can differ greatly from the actual exposed surface. Some samples are also clipped by the Y320 build limit while climate depth remains positive there. For example, a sampled mountaintop at X256,Z-3072 has Thermal Caves across its whole surface at Y318-320. This should be addressed independently of wetland lowering.

A separate Normal-world survey sampled 286 chunks on a 768-block grid across the same three seeds. It followed the **same 67,384 initially dry columns** from NOISE through SURFACE, querying one block above the resulting ground or water surface:

| Seed | Columns | Cave positions before shaping | Cave positions afterward |
| --- | ---: | ---: | ---: |
| 1 | 25,407 | 34 | 257 |
| 8675309 | 21,349 | 290 | 849 |
| -2026 | 20,628 | 94 | 94 |
| Total | 67,384 | **418 (0.62%)** | **1,200 (1.78%)** |

The number of near-surface cave positions increased **2.87 times**. Newly exposed positions in these samples were concentrated in Marsh, Bamboo Wetlands and Calanchi; eight occurred in Alpine Massif near a depth boundary. The targeted full-decoration cases are deliberately chosen examples and should not be interpreted as a biome-wide probability.

## Observed consequences before the fix

- **Surface and cave features conflict.** Cave patches can replace visible ground, while surface features with vanilla biome filters become ineligible. Features that use Redux's depth-zero surface query can still run, producing mixed vegetation and materials. A biome remaining in the chunk's air above the ground can also keep its chunk-wide features scheduled, so missing at ground does not mean every feature disappears.
- **Custom cave identity can be incomplete outdoors.** The crystal/ice/sandstone wall-coating pass deliberately stops 12 blocks below the local surface. In a sampled Amplified Ice Caves area, the geological surface had 209 stone columns and 47 snow columns, with no ice cap. A cave-biome label is not evidence that its identifying cave wall treatment reaches the exposed surface. That pass also caps its scan at Y128, which is a separate limitation for genuine high-altitude underground caves.
- **Creature pools change.** In both complete Dripstone conversions, the intended seven available creature types become an empty creature pool at all sampled ground positions. At the screenshot location, the Bamboo Wetlands pool, including alligators and crabs, is replaced by the Underground Jungle frog/turtle pool. These measurements concern eligibility, not observed entity counts; normal spawn conditions still apply.
- **Structure biome eligibility changes.** Expected witch huts and swamp portals lose biome eligibility at affected wetland positions. In other samples, village, desert structure or iceologer-cabin eligibility is lost. This measures biome predicates, not a guarantee that a structure candidate would otherwise have generated; structures have their own heights, rarity and terrain checks. It does not demonstrate inaccessible strongholds.
- **Weather and climate effects can disagree with latitude and materials.** Biome selection temperature is distinct from the selected biome's intrinsic temperature. Ice Caves had intrinsic temperature 0.5 in the investigated build, for example, so selecting it on a snowy slope changed the precipitation/freezing conditions. The fix sets it to 0. Colors, sounds, biome particles, local Redux effects and fishing/spawning rules can follow the cave identity where they query the actual biome.
- **Air can retain a different surface identity.** Flying upward can return the expected surface biome without horizontal travel. Biome searches sample three-dimensional space and can therefore identify a biome layer above the ground. Exploration advancement criteria also consume actual biome identity, allowing cave-biome discovery without entering an underground chamber.

The earlier audit checked feature generation with fixed-biome fixtures and checked broad climate maps at depth zero. Those checks established that biomes were reachable and features worked in their intended environments, but missed agreement between the **final surface** and the **stored three-dimensional biome field**. The added diagnostics explicitly compare those stages.

## Repair direction

Retain genuine cave mouths and rare exposed caverns, while preventing broad surface landforms from accidentally turning ordinary regions into cave ecosystems.

The primary repair should make the biome depth model agree with final large-scale terrain shaping. Wetlands should either be selected on suitable low terrain or use a shared surface-height model for both shaping and biome sampling. Merely moving more decoration to the depth-zero query would hide some visual symptoms while leaving weather, spawns, structures and biome discovery inconsistent.

Amplified additionally needs climate-depth calibration against its actual exposed terrain and height ceiling. Raising every cave biome's depth threshold globally would suppress legitimate shallow and high-altitude caves without resolving the underlying disagreement.

If surface cave discoveries should have deliberate rarity, give them a seeded regional rule or a rare landform such as a sinkhole, with matching decoration and ecology. Current occurrence is governed by how far a landform happens to cut through a pre-existing biome layer; it has no explicit rarity control.

## Reproducing the diagnostics

The opt-in runner uses isolated test levels and restores normal GameTest metadata afterward. It is not registered in the ordinary test entrypoints. Run these in order, using `gradlew` instead of `gradlew.bat` on other platforms:

```powershell
./gradlew.bat runGameTest -I scripts/diagnostics/surface-caves.gradle --no-configuration-cache --offline -PsurfaceCavePhase=noise
./gradlew.bat runGameTest -I scripts/diagnostics/surface-caves.gradle --no-configuration-cache --offline -PsurfaceCavePhase=chunks
./gradlew.bat runGameTest -I scripts/diagnostics/surface-caves.gradle --no-configuration-cache --offline -PsurfaceCavePhase=survey
```

Outputs in `build/reports/surface-caves/`:

- `noise-surfaces.json`: three seeds for each of the three presets, including vertical offsets and representative coordinates.
- `chunk-stages.json`: 21 targeted cases through NOISE, SURFACE, CARVERS and full decoration; ground materials, creature pools, biome-filter decisions and structure predicates.
- `screenshot-column.json`: the measured vertical biome/depth profile used in the illustration.
- `surface-survey.json`: matching NOISE/SURFACE column counts, discovery-region membership and remaining outlier coordinates across three seeds.
- `surface-survey.json`: the paired Normal-world sample before and after landscape shaping.

Existing saves retain their serialized biome palettes and noise-setting keys, so their exact frequencies may differ from this working tree's newly created continental presets.
