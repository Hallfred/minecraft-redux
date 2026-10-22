# Minecraft Redux

Fabric mod for Minecraft 1.21.1 with expanded Overworld terrain generation.

## World generation

- **Larger biomes:** temperature, vegetation, continentalness, erosion, and ridge noise wavelengths are doubled. This makes biome regions roughly twice as wide (roughly four times the area), while keeping coastlines, rivers, and mountain biomes tied to their terrain. Individual biome sizes still vary by seed.
- **Deeper, varied oceans:** a shallow coastal shelf descends gradually through a continental slope into deep basins, retaining the existing offshore depth targets. Broad basins and winding ridges add seabed relief, fading out toward the shelf and mushroom islands. Land-side spline anchors and sea level (Y=63) stay unchanged.
- **Underground rivers:** winding channels carve through inland terrain with sufficient overhead cover, between Y=50 and Y=78. Aquifer floodedness and barrier controls fill the lower channel to sea level, leaving room above the water. They can connect to existing caves.
- **Lava tunnels:** separate winding channels carve between Y=-60 and Y=-44, crossing the vanilla lava level at Y=-54. Bedrock generation stays vanilla.
- **Deeper strongholds:** layouts target Y=-54 to Y=-20, keeping their rooms together and above bedrock and the bottom lava layer. Taller layouts anchor at Y=-54 and extend upward as needed.
- **Rarer structures:** vanilla structure placement grids have twice the spacing and separation, for roughly one quarter of the candidate density. Mineshaft and buried treasure probabilities are quartered instead. Stronghold ring distances are doubled while retaining all 128 strongholds. Biome eligibility and structure exclusions still affect actual counts.

The terrain changes apply automatically to Default, Large Biomes, and Amplified Overworlds. Large Biomes receives the same additional doubling relative to its vanilla scale. Structure rarity changes apply across the Overworld, Nether, and End, including structures enabled in Superflat. Nether, End, and Superflat terrain settings are unchanged. Modded structure sets are not modified.

Use a new world to see the complete result. Existing chunks are not regenerated; newly explored terrain uses the new settings and can meet older terrain at visible boundaries. Other mods/datapacks that override the same vanilla noise settings or terrain density functions require compatibility work.

The approach is inspired by [Tectonic's rewrite-squared branch](https://github.com/Apollounknowndev/tectonic/tree/rewrite-squared), particularly its combination of channel density functions and aquifer controls. This implementation uses vanilla density function types and has no Tectonic dependency. It does not import Tectonic's full terrain system.

## Development

Use Java 21 or newer and the Gradle wrapper:

```powershell
.\gradlew.bat runDatagen
.\gradlew.bat build
```

`ReduxWorldgenProvider` in `src/client/java/com/haugen/redux/client` contains the generation parameters. It reads the original Minecraft jar, modifies the relevant worldgen definitions, and writes the resulting JSON to `src/main/generated`. Those resources are checked in and included in the mod jar, so normal builds do not need to run data generation.

After changing generation parameters, run `runDatagen` before building. Data generation also reloads all worldgen registries using Minecraft's codecs and checks interpolated terrain columns for water with air above it, lava with air above it, and deep ocean floors across three seeds and all three supported presets. Ocean checks sample the full offshore slope for sudden steps and require at least 24 blocks of seabed variation across 48 deep basin columns per seed and preset. It also compares structure candidate densities over a 2048-by-2048-chunk area, checks stronghold ring spacing and count, and generates 24 complete stronghold layouts to verify depth, bedrock clearance, and portal rooms. These checks do not replace visual inspection or full world generation testing.

## License

This template is available under the CC0 license. Feel free to learn from it and incorporate it in your own projects.
