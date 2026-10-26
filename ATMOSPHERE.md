# Redux atmosphere — lighting and fog pass

Target: Minecraft 1.21.1, Fabric, Java 21, official Mojang mappings.

## What changes

- Client-only Overworld lightmap with neutral grayscale block light and a nonlinear
  falloff. Sky and block light use the brighter contribution, rather than adding
  together. Unlit areas have a small configurable brightness floor.
- Day/night light changes derive fractional darkening levels from the client's
  rendered time/weather brightness, allowing smooth sunset and sunrise transitions
  instead of stepping between whole light levels. The first prototype incorrectly used the
  inherited no-argument darkness field; that left outdoor night light too bright.
- Brightness slider remains effective, at 25% of its normal gamma lift by default.
- Distance fog begins at 35% of its end distance. Clear-weather fog ends
  at up to 144 blocks; rain gradually reduces that cap to 96 blocks.
- Surface fog smoothly shortens toward a 116-block cap at night to counter the
  increased visibility of distant silhouettes as sunset fog colors darken.
  Sunrise smoothly restores the daytime cap; vanilla sunset colors remain in use.
- Sky fog also ends at the capped distance to reduce the horizon mismatch.
- Underwater fog uses the same start fraction and sky treatment, with a separate
  32-block end cap that does not vary with rain.
- Vanilla fog color, biome colors, day/night sky, and fog shape remain in use.
- With surface distance fog active, omit vanilla's unfogged sunrise/sunset sky
  overlay. Its glow otherwise reveals silhouettes of fully fogged terrain around
  sunset (including around 11500 ticks). The sun, moon, stars, and vanilla's
  directional sunrise/sunset fog tint remain in use.

No server gameplay, spawning, actual light levels, terrain generation, or campfire
code changes. No terrain textures are included in this first pass. Existing
resource packs can still supply block textures; no copied assets from the supplied
Beta 1.7.3 Lighting pack are bundled.

This is a Beta-inspired starting point for visual tuning, not an exact Beta renderer.

## Configuration

First client startup creates `config/minecraft-redux-atmosphere.properties`
under that Minecraft instance (`run/config/` when launched from Gradle).
Restart the client after edits. This revision automatically upgrades unchanged
first-prototype fog defaults to the lighter values below and records configVersion=2.
The field initializers at the top of `AtmosphereConfig.java` define all defaults,
including generated properties and fallbacks. Saved properties override these defaults;
changing a source default does not replace an existing saved value.
Custom values and lighting settings are preserved. Missing values are added using
defaults. Invalid numbers and booleans use defaults; numbers (including fallbacks)
are clamped to sensible ranges.
Existing config files automatically receive the `underwaterFogDistance` and
`nightFogDistance` settings without changing custom values.

| Setting | Default | Purpose |
| --- | --- | --- |
| enabled | true | Master switch |
| lighting | true | Enable the lightmap replacement |
| fog | true | Enable distance fog changes |
| fogStartFraction | 0.35 | Fog begins at this fraction of its end distance |
| fogDistance | 144 | Clear-weather fog end cap in blocks |
| nightFogDistance | 116 | Nighttime surface fog end cap; set equal to fogDistance for a fixed day/night cap |
| rainFogDistance | 96 | Rain fog end cap in blocks |
| underwaterFogDistance | 32 | Underwater fog end cap in blocks (1–1024) |
| minimumBrightness | 0.04 | Unlit brightness floor, before gamma |
| gammaInfluence | 0.25 | Strength of the brightness slider's gamma lift |

Fog never extends the current vanilla fog end distance or available render distance.
The day/night cap blends smoothly with the sun's position, independently of the
brightness slider. Rain can shorten this cap further but never extends it.
A lower render distance therefore still shortens visibility. For an initial
comparison, use 12–16 chunks and keep that setting fixed between screenshots.
Underwater terrain fog begins at `fogStartFraction` of its capped end distance
(11.2 blocks at the default 32-block cap). Vanilla water adaptation and biome
limits can shorten that distance further. Water colors and fog shape remain vanilla.

## Special cases and compatibility

Nether, End, and custom dimensions retain vanilla rendering. Lava, powder
snow, and thick environmental fog retain vanilla handling. The lightmap falls
back to vanilla while the camera is submerged, during lightning/boss darkening,
or while the camera entity has Night Vision, Darkness, Blindness, or Conduit
Power. This preserves vanilla effect behavior but can produce a visible lighting
change as those states begin/end. Underwater distance fog uses the settings above;
Blindness and Darkness retain vanilla fog handling, including underwater.

Renderer replacements and shader packs are unverified; they can bypass or alter
these hooks. Use the `lighting` and `fog` switches independently to diagnose conflicts.
