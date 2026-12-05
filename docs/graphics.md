# World rendering

The atmosphere ships with the Fabric 1.21.1 client. The current build uses Fabric
Loader 0.19.5, Fabric API 0.116.17+1.21.1, and bundled Sodium 0.8.13+mc1.21.1.
The prototype uses the existing Fabric world render callback and vanilla post-pass
loader. This gives it direct access to the current scene, lightmap, and heavy fog
without managing a second rendering pipeline or installing a shader pack.

## Pass order

1. The lightmap shades materials with separate falloff curves for block light
   and skylight. Firelight is amber, shaded skylight is cool, and high daylight
   tends toward cream. Gamma lifts partially lit surfaces above the existing
   unlit floor. The renderer
   retains its vertex ambient occlusion setting. Terrain fog, sky horizon,
   underwater fog, and surface water haze use their existing settings.
2. At the end of world rendering, Phase 3 renders nearby terrain into a
   1024 x 1024 orthographic sun-depth map and extracts bright warm sources into
   a quarter-resolution bloom target. The composite uses reconstructed geometry
   normals for cream daylight and a receiver-plane depth comparison with a sub-texel tent filter for soft shadows.
   Then it reconstructs view distance and ray height from depth. It blends height-dependent exponential scattering and
   distant desaturation toward the existing sky/fog gradient, and resolves the
   heavy fog cutoff into that same gradient.
3. A linear-light highlight shoulder compresses the SDR scene. Saturation, soft
   contrast, the lifted toe, and luma-weighted split toning operate on encoded RGB
   after conversion back to display space. Grading limits the lift and tint near
   black to preserve the existing dark lightmap.
4. Screen-space monochrome grain uses triangular noise, interpolated spatially
   and between time samples, with less amplitude in shadows and highlights.
   The hand and HUD render after the pass.

The full-screen shader separates scattering, tone mapping, grading, and grain into
functions. It uses one same-pixel scene-color fetch. Lighting samples only
separate depth and bloom targets. Bundled
shaders can write directly to the detached scene-color attachment using a texture
barrier. Older GPUs and resource-pack overrides use a separate color target and copy.

## Installation and settings

Launch the client normally. Installed clients read
`config/minecraft-redux-atmosphere.properties` in their instance. Edit the file
and press **F3+T** to reload the settings and shader resources in game.
Development launches use the defaults in `AtmosphereConfig.java` unless started
with saved settings enabled.

```powershell
./gradlew.bat runClient -PatmosphereUseConfig=true
```

Gradle copies assets into the development classpath at launch. Rebuild client
resources after source shader edits, then reload them in game.

| Key | Default | Range or effect |
| --- | --- | --- |
| `referenceMode` | false | Bypass image treatment, added fog, stylized lighting, and the Phase 4 effects |
| `toneMapping` | true | Enable the highlight shoulder |
| `highlightCompression` | 0.12 | 0–0.50 |
| `painterlyGrading` | true | Enable saturation, contrast and the lifted toe |
| `saturation` | 0.92 | 0–1.25 |
| `gradeContrast` | 0.95 | 0.75–1.25 |
| `blackLift` | 0.008 | 0–0.03 |
| `splitToning` | true | Enable cool shadows and warm highlights |
| `splitToneStrength` | 0.035 | 0–0.10 |
| `filmGrain` | true | Enable grain |
| `grainStrength` | 0.025 | 0–0.08 |
| `grainSize` | 1.3 | 1–4 pixels at 1080p, scaled by viewport height with a one-pixel minimum |
| `grainRefreshHz` | 16 | 0–30 Hz. Zero freezes grain |
| `atmosphericPerspective` | true | Enable the additional Overworld air scattering |
| `hazeStart` | 28 | 0 to 96 blocks. Added depth haze starts here or earlier on a short fog range |
| `airDensity` | 0.00225 | 0–0.02 per block |
| `groundFogScale` | 30 | 8–96 blocks above sea level |
| `rainDensityMultiplier` | 2 | 1–4 at full rain |
| `distantDesaturation` | 0.20 | 0–0.50, weighted by scattering |
| `stylizedLighting` | true | Enable Phase 3 light colors, sunlight, shadows and firelight bloom |
| `sunlightStrength` | 0.16 | 0 to 0.40. Zero disables the direct sunlight tint |
| `sunShadowStrength` | 0.34 | 0 to 0.65. Zero skips the sun-depth pass |
| `firelightBloom` | 0.075 | 0 to 0.20. Zero skips the bloom pass |
| `painterlySky` | true | Shape the Overworld sky gradient and directional dusk color |
| `painterlyClouds` | true | Two drifting painted cloud layers, subject to the Clouds option |
| `stylizedWater` | true | Enable water ripples, simplified sky reflection, and shallow shoreline foam |
| `biomeAtmosphere` | true | Apply the biome and dimension atmosphere profiles |

Existing `enabled`, `lighting`, `fog`, fog distances, and water haze settings
still apply. The old bloom, heat shimmer, and vibrance settings are obsolete.

## Rendering limits

The source framebuffer is SDR, so the shoulder can soften bright tones already
present in the image. Recovery of clipped highlights would require an HDR scene
buffer. The added fog uses the client’s interpolated biome fog and sky colors,
including its time-of-day and weather response. Ground mist approximates valleys
using height above sea level. The added scattering fades with camera skylight
so dark interiors keep their existing visibility. Added scattering is limited to the Overworld in air
and inherits the existing horizon pass’s visibility conditions. Submerged views
and other dimensions use their existing fog. Transparent water and particles
share the composited image and resolve against the available scene depth, so haze
can follow geometry behind a translucent surface.

Phase 3 lighting is applied in the Overworld in air. Sunlight and shadows fade
with rain, low sun and low camera skylight. Cast shadows fade earlier than
the sunlight tint near sunrise and sunset, where shallow projection angles
are less stable. The shadow map reuses the current
chunk render lists for opaque and cutout terrain, so culled or unloaded sections
and entities do not cast into it. It fades between 32 and 50 blocks. Bloom uses
warm colour and brightness from the SDR scene as a proxy for emission.
Special vision, lightning and boss darkening bypass Phase 3.

## Environmental rendering

The Overworld horizon shader includes a subdued zenith gradient and a warm band
toward the sun around dawn and dusk. It draws two world-anchored procedural
cloud layers at Y 184 and Y 256, using softly painted, world-aligned shapes
and a limited palette. Rain increases coverage and dims the clouds. The layers fade toward the
horizon and as the camera approaches from below. The normal Clouds option can
disable them. The painterly sky and clouds use the Overworld fog horizon path.
The cloud layer draws over the sun, moon and stars so it can cover them.

The water shader reuses the depth-tested surface mesh and sampled column depth.
Two world-anchored waves break up the grazing sky tint and broad sun glint.
Shallow source-water cells adjoining solid banks get thin, intermittent foam
close to the camera. Flowing surfaces and underwater views keep their existing
rendering. The reflection uses sky color and direction without a reflected
scene render.

`assets/minecraft-redux/atmosphere/biomes.json` defines the client profiles.
Entries match in file order by biome ID, dimension ID, or biome tag prefixed
with `#`. Fog color multipliers are bounded from 0.5 to 1.5 and scattering
density from 0.4 to 2.0. Boundary transitions blend toward the new profile
with a roughly 0.7-second time constant. Overworld profiles affect the fog
color, depth scattering, and terrain fog distance. Nether and End profiles
tint their existing fog and preserve native distances.

The clear, night, and rain fog defaults are 160/140/120 blocks. Added depth
haze starts at 28 blocks under the default clear-weather range and ramps up
over the following 26 blocks. Migration updates saved values that still match
the previous defaults.
Existing special-vision behavior and the true-darkness lightmap remain in use.

## Image treatment and fog review

The local `ShaderReviewTerrain` save uses seed `5370673477805771163`, the Overworld
noise preset, and small constructed fixtures for the Hearth, torch cave, stone
interior, and fog markers. A copy of the Continental save hit a separate
worldgen feature-order cycle, so it was replaced for this review. The capture
client used 1920 ? 1080, 16 chunks, a 70? field of view, gamma set to zero, and
creative flight to hold the exact pose.

Disable daylight and weather cycles before applying the conditions below. Use
`/tp @s <x> <y> <z> <yaw> <pitch>` while flying. Compare the previous renderer,
reference mode, image treatment with atmospheric perspective disabled, and both
phases enabled. Fixed-pose comparisons freeze the grain phase. The separate
temporal capture uses the default 16 Hz. The captures, camera log and timing CSV
are in `run/screenshots/shader-review`.

| Scene | Teleport arguments | Time | Weather |
| --- | --- | --- | --- |
| Forest edge | `736.5 65 960.5 32 2` | 1000 | Clear |
| Alpine meadow | `2144.5 90 3040.5 0 8` | 6000 | Clear |
| Mountain vista | `1440.5 136 -2271.5 30 10` | 6000 | Clear and rain |
| Active Hearth | `17.5 144 3.5 0 6` | 13000 | Clear |
| Torchlit cave | `1.5 144 3.5 0 4` | 6000 | Clear |
| Stone interior | `33.5 144 3.5 0 4` | 6000 | Clear |
| Fog distance markers | `0.5 180.5 0.5 0 0` | 6000 | Clear and rain |
| Shoreline night | `832.5 66 832.5 0 6` | 18000 | Clear |
| Shoreline and HUD | `832.5 66 832.5 0 6` | 6000 | Clear |

The torch cave's dark crop (pixels 825?1129 by 390?579) has median 8-bit
luma 3 in both reference and full mode. Torchlit blocks remain visible. The
mountain capture shows separation between the near slope and the distant
ridges. In clear weather, the 112-block marker is faint and the markers at
128 blocks and beyond merge into the horizon. In rain, even the 88-block marker
is barely visible. In a stationary meadow crop, the median consecutive-frame
change at the default grain rate was 1.3 RMS luma levels out of 255. The HUD capture retains clean opaque hotbar borders, with the graded
world showing through its translucent areas. The hand renders after the shader.

### In-game performance

OpenGL elapsed-time queries bracketed the world atmosphere callback on an
RTX 4080 SUPER with VSync off. Figures are median GPU milliseconds over
approximately three seconds per fixed view. The callback timing includes
the existing water-haze and horizon work. The legacy column captures the
previous bloom, vibrance, and heat-haze renderer using its development defaults.

| Scene | Legacy | Reference | Tone and grading | Image treatment | Full |
| --- | ---: | ---: | ---: | ---: | ---: |
| Mountain vista | 0.063 | 0.022 | 0.029 | 0.042 | 0.044 |
| Torchlit cave | 0.071 | 0.027 | 0.032 | 0.045 | 0.046 |
| Fog distance markers | 0.061 | 0.020 | 0.028 | 0.042 | 0.043 |

Median whole-frame intervals ranged from 0.36 to 0.44 ms at the vista and
from 0.30 to 0.33 ms in the cave during these stationary samples. The interval
includes chunk and renderer activity; it varied more than the queried pass.
A prior standalone 1080p OpenGL draw measured roughly 0.041 ms with all effects
enabled on the same GPU.

## Lighting review

Matched captures in `run/screenshots/shader-phase3` compare Phase 2, Phase 3,
and Phase 3 with the shadow pass disabled. A stone platform at
`/tp @s 4.5 178 0.5 0 24`, time 3800, tests the sun angle and shadow edges.
The vista uses the same time. The Hearth and cave keep the settings above.
The shadow toggle removes the cast shadows from both stone towers independently
of the daylight tint. The cave crop stayed at median luma 3 out of 255.

Representative world atmosphere callback timings at 1080p on the RTX 4080 SUPER
are median GPU milliseconds. Phase 2 here means `stylizedLighting=false` on
the Phase 3 client.

| Scene | Phase 2 | Phase 3 | Phase 3 with shadows disabled |
| --- | ---: | ---: | ---: |
| Stone platform | 0.048 | 0.095 | 0.077 |
| Mountain vista | 0.046 | 0.098 | 0.068 |
| Active Hearth | 0.047 | 0.067 | 0.066 |
| Torchlit cave | 0.046 | 0.066 | 0.066 |

## Environmental rendering review

Seven matched 1080p captures compare the Phase 3 look and fog defaults with
Phase 4 in the local review save. They cover daylight, dusk, rain, night,
alpine haze, the coast, and a shallow pool. The raw images, camera poses and
GPU timings are in `run/screenshots/shader-phase4`.

Whole-world GPU timer queries included the sky and terrain passes. The median
increase across the captured views was 0.008 to 0.037 ms on the RTX 4080 SUPER.
The coast measured 0.202 to 0.227 ms, and the dusk view measured 0.168 to
0.201 ms. Nether and End palettes were outside the capture run.

## Continental refinement review

The fresh Normal world `ContinentalShaderReview` uses seed 1 and the Continental
noise and biome presets. The review revisited each view after the loaded chunk
and rendered section counts stabilized. The captures in
`run/screenshots/shader-phase6` include a forest near spawn, mud beach,
Jagged Peaks, rain over the marsh, a night coast, and a torchlit test cave.
The forest pan uses the default 16 Hz grain refresh. The fixed-pose captures
freeze the grain phase. The dark cave crop still measured median luma
3 out of 255 in all three render modes.

Alpine fog now also applies to the vanilla mountain tag. Biome profile lookup
reuses the current camera-block sample within a game tick while the color and
density still blend per frame. Zero-refresh grain avoids sampling a second
noise frame. Rays below the cloud fade skip cloud noise.

The reduced-effects comparison uses the settings below. It keeps graded
color, atmospheric perspective and stylized water.

```properties
filmGrain=false
sunShadowStrength=0
firelightBloom=0
painterlyClouds=false
```

On the RTX 4080 SUPER at 1080p, the coast's median world GPU time was
0.187 ms with full effects and 0.111 ms with reduced effects. At the forest
pose it was 0.286 ms and 0.186 ms. The capture folder includes the full
timing CSV and the camera pose for each comparison.
