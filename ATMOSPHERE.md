# Redux atmosphere — lighting and fog pass

Target: Minecraft 1.21.1, Fabric, Java 21, official Mojang mappings.

## What changes

- Client-only Overworld lightmap with neutral grayscale block light and a nonlinear
  falloff. Sky and block light use the brighter contribution, rather than adding
  together. Unlit areas have a small configurable brightness floor.
- Day/night light changes derive integer darkening levels from the client's
  rendered time/weather brightness. The first prototype incorrectly used the
  inherited no-argument darkness field; that left outdoor night light too bright.
- Brightness slider remains effective, at 25% of its normal gamma lift by default.
- Distance fog begins at 35% of its end distance. Clear-weather fog ends
  at up to 144 blocks; rain gradually reduces that cap to 96 blocks.
- Sky fog also ends at the capped distance to reduce the horizon mismatch.
- Vanilla fog color, biome colors, day/night sky, and fog shape remain in use.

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
Custom values and lighting settings are preserved. Missing values use defaults. Invalid numbers use
fallbacks; finite numbers are clamped to sensible ranges.

| Setting | Default | Purpose |
| --- | --- | --- |
| enabled | true | Master switch |
| lighting | true | Enable the lightmap replacement |
| fog | true | Enable distance fog changes |
| fogStartFraction | 0.35 | Fog begins at this fraction of its end distance |
| fogDistance | 144 | Clear-weather fog end cap in blocks |
| rainFogDistance | 96 | Rain fog end cap in blocks |
| minimumBrightness | 0.04 | Unlit brightness floor, before gamma |
| gammaInfluence | 0.25 | Strength of the brightness slider's gamma lift |

Fog never extends the current vanilla fog end distance or available render distance.
A lower render distance therefore still shortens visibility. For an initial
comparison, use 12–16 chunks and keep that setting fixed between screenshots.

## Special cases and compatibility

Nether, End, and custom dimensions retain vanilla rendering. Lava, water, powder
snow, and thick environmental fog retain vanilla handling. The lightmap falls
back to vanilla while the camera is submerged, during lightning/boss darkening,
or while the camera entity has Night Vision, Darkness, Blindness, or Conduit
Power. This preserves vanilla effect behavior but can produce a visible lighting
change as those states begin/end. Underwater fog is intentionally unchanged.

Renderer replacements and shader packs are unverified; they can bypass or alter
these hooks. Use the `lighting` and `fog` switches independently to diagnose conflicts.
