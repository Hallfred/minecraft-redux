# Graphical presentation

Redux uses a restrained palette inspired by vertex-lit console games: warm block light,
cool shaded surfaces and smooth color interpolation across the existing geometry. The
palette comes from the lightmap, so terrain, entities and held items share the treatment
with both Sodium and the vanilla renderer. Existing special-vision and dimension lighting
rules continue to take precedence.

Bloom adds a soft halo to nearby bright world surfaces using two quarter-resolution buffers.
Depth reconstruction fades its sources out within 64 blocks, or earlier in dense fog,
so bright distant terrain cannot turn the fog boundary into a glowing band. The sky is
excluded from highlight extraction.

A gentle contrast curve gives shadows and highlights more separation while preserving
black and white. Adaptive vibrance lifts muted foliage and flowers more than colors that
are already strongly saturated. This grading fades out toward the fog boundary and leaves
the sky color intact.

Grading can run in place on supported GPUs. Heat haze reads neighboring pixels and uses
a separate color buffer. These effects preserve scene depth and run before the hand and HUD.

Water receives a thin surface haze tinted by its biome water color and the sky. A smooth
Schlick-style angle curve makes it faint when looking down and stronger when looking
across the surface. The surface sheen fades within 48 blocks, and deep-water attenuation
fades out to 64 blocks horizontally. The renderer reuses loaded column samples across
camera movements between half-second refreshes. Submerged visibility falls as the
camera moves farther below the surface.

Overworld horizon fog uses a shared color for the sky and distant terrain, and celestial objects fade at the horizon.
Heat haze adds a small shimmer to sunlit terrain in deserts, badlands, Scorched Dunes, and Sandstone Valley.

In the IDE, edit the field initializers in
[AtmosphereConfig.java](../src/client/java/com/haugen/redux/client/atmosphere/AtmosphereConfig.java)
and relaunch **Minecraft Client**. Development runs use these Java defaults directly.
The existing properties file is preserved and does not override source edits.

Installed clients load `config/minecraft-redux-atmosphere.properties` in their instance.
Restart the client after editing it. Existing configuration files gain new keys
automatically while retaining custom values. To test this saved-settings behavior in
development, run:

```powershell
.\gradlew.bat runClient -PatmosphereUseConfig=true
```

The startup log identifies the active source and effective lighting, bloom, grading
and fog values. Numeric settings are clamped to the ranges below.

| Setting | Effect |
| --- | --- |
| `enabled` | Master switch for Redux atmosphere |
| `lighting` | Existing contrast and brightness curve |
| `coloredLighting` | Warm block light and cool shade |
| `coloredLightStrength` | Color intensity, from 0 to 1 |
| `bloom` | Highlight halos |
| `bloomStrength` | Halo intensity, from 0 to 0.4 |
| `bloomThreshold` | Highlight cutoff with a soft transition, from 0.5 to 1 |
| `colorGrading` | World contrast and adaptive vibrance |
| `contrast` | Contrast, from 0.8 to 1.35; 1 is neutral |
| `vibrance` | Selective saturation boost, from 0 to 0.5; 0 is neutral |
| `waterSurfaceFog` | Angle-dependent water haze |
| `heatHaze` | Daytime shimmer in dry, exposed biomes |
| `waterSurfaceStrength` | Base water-haze opacity, from 0 to 0.5 |

Configuration version 3 reduces unchanged prototype bloom intensity and updates its old
highlight threshold. Custom values and existing fog settings are retained.
