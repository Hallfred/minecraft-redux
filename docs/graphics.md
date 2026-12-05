Ã¯Â»Â¿# World rendering

The atmosphere ships with the Fabric 1.21.1 client. The current build uses Fabric
Loader 0.19.5, Fabric API 0.116.17+1.21.1, and bundled Sodium 0.8.13+mc1.21.1.
The prototype uses the existing Fabric world render callback and vanilla post-pass
loader. This gives it direct access to the current scene, lightmap, and heavy fog
without managing a second rendering pipeline or installing a shader pack.

## Pass order

1. The existing lightmap shades materials. Terrain fog, sky horizon, underwater fog,
   and surface water haze are rendered with their existing settings.
2. At the end of world rendering, the shader reconstructs view distance and ray
   height from depth. It blends height-dependent exponential scattering and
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
functions. It uses one same-pixel color fetch and at most one depth fetch. Bundled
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
| `referenceMode` | false | Bypass both new phases for comparisons against the base lightmap, fog and water haze |
| `toneMapping` | true | Enable the highlight shoulder |
| `highlightCompression` | 0.12 | 0Ã¢â‚¬â€œ0.50 |
| `painterlyGrading` | true | Enable saturation, contrast and the lifted toe |
| `saturation` | 0.92 | 0Ã¢â‚¬â€œ1.25 |
| `gradeContrast` | 0.95 | 0.75Ã¢â‚¬â€œ1.25 |
| `blackLift` | 0.008 | 0Ã¢â‚¬â€œ0.03 |
| `splitToning` | true | Enable cool shadows and warm highlights |
| `splitToneStrength` | 0.035 | 0Ã¢â‚¬â€œ0.10 |
| `filmGrain` | true | Enable grain |
| `grainStrength` | 0.025 | 0Ã¢â‚¬â€œ0.08 |
| `grainSize` | 1.3 | 1Ã¢â‚¬â€œ4 pixels at 1080p, scaled by viewport height with a one-pixel minimum |
| `grainRefreshHz` | 16 | 0Ã¢â‚¬â€œ30 Hz. Zero freezes grain |
| `atmosphericPerspective` | true | Enable the additional Overworld air scattering |
| `airDensity` | 0.0025 | 0Ã¢â‚¬â€œ0.02 per block |
| `groundFogScale` | 30 | 8Ã¢â‚¬â€œ96 blocks above sea level |
| `rainDensityMultiplier` | 2 | 1Ã¢â‚¬â€œ4 at full rain |
| `distantDesaturation` | 0.20 | 0Ã¢â‚¬â€œ0.50, weighted by scattering |

Existing `enabled`, `lighting`, `fog`, fog distances, and water haze settings
still apply. The old bloom, heat shimmer, and vibrance settings are obsolete.

## Rendering limits

The source framebuffer is SDR, so the shoulder can soften bright tones already
present in the image. Recovery of clipped highlights would require an HDR scene
buffer. The added fog uses the clientÃ¢â‚¬â„¢s interpolated biome fog and sky colors,
including its time-of-day and weather response. Ground mist approximates valleys
using height above sea level. The added scattering fades with camera skylight
so dark interiors keep their existing visibility. Added scattering is limited to the Overworld in air
and inherits the existing horizon passÃ¢â‚¬â„¢s visibility conditions. Submerged views
and other dimensions use their existing fog. Transparent water and particles
share the composited image and resolve against the available scene depth, so haze
can follow geometry behind a translucent surface.

## In-game review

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
