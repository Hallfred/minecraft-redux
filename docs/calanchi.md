# Calanchi

Calanchi is a warm, dry badlands variant with gently rolling limestone hills. Limestone forms most of the exposed rock and its subsoil, with occasional sandy areas and light gray terracotta. Clay occurs only in small, shallow, infrequent pockets. Broader grass and coarse-dirt patches support scattered oaks and cypresses, more frequent woodland stands, and low oak shrubs. Short grass takes on the biome's golden tint among these soil patches, while golden grass can also grow on the limestone. Existing Grapevine Fields boulders form occasional rock piles on sandy ground. Dead bushes, reeds, and lily pads add occasional detail.

Large, irregular freshwater springs have clay beds, sloping limestone banks, and roughly 10 to 12 blocks of open water across. The banks blend into the surrounding hills. They attempt placement once per nine chunks and only form where the whole basin has a supported floor, a gentle slope, and enough room inside the biome. Each basin fits inside its completed terrain chunk, preserving it when neighboring chunks generate. Steep terrain, caves immediately underneath, existing water, and structure reservations prevent placement.

## Natural placement

Calanchi occupies the 0.15 to 0.55 weirdness band of badlands climate cells in normal, large-biome, and amplified worlds. Negative weirdness retains Petrified Badlands; the remaining positive bands retain their original badlands variants. The same split applies to the vanilla climate source used by older saves. Existing chunks keep their terrain; new chunks can contain Calanchi.

Use `/locate biome minecraft-redux:calanchi` to find it in a world with commands enabled.

The biome inherits vanilla badlands structure and worldgen tags. Its sparse wildlife includes rabbits, sheep, lizards, vultures, and warm goats. The grass tint is golden and the foliage is muted olive.

## Reusable features

| Feature | Step | Purpose |
| --- | --- | --- |
| `terrain/gentle_hills` | Raw generation | Lower, softer hills, blended toward neighboring biomes and sea level |
| `terrain/pale_clay_soil` | Raw generation | Limestone and light gray terracotta, with restrained sediments and broader soil patches |
| `pools/broad_clay_spring` | Lakes | Large freshwater basins with limestone banks and clay beds |
| `vegetation/clearing_boulders` | Vegetation | Existing Grapevine Fields rock piles in sandy pockets |
| `vegetation/oak_cypress_scattered` | Vegetation | Two attempts per chunk using the existing oak and cypress trees |
| `vegetation/oak_cypress_groves` | Vegetation | Seven grouped tree attempts once per six chunks |
| `vegetation/sparse_dry_shrubs` | Vegetation | Sparse placement of the existing small arid oak bush |
| `vegetation/sparse_short_grass` | Vegetation | Three attempts per chunk using the existing vanilla patch on the live surface |

IDs use the `minecraft-redux:` namespace. Terrain shaping, surface material, pools, and vegetation remain independent. The tree placements share the `vegetation/oak_cypress` configured selector, which references the existing checked trees. Boulders, vanilla dead bushes, sugar cane, lily pads, and Redux golden grass are reused directly. Soil and grasses follow the live ground height after reshaping. Golden grass supports limestone and pale sediments and remains last in the vegetation list to preserve the runtime feature order.

GameTests cover limestone dominance, clay rarity and pocket size, light gray terracotta, gentle slopes, broader soil coverage, increased grass and trees, reused boulders, plant survival, spring size and enclosure, unsafe-site rejection, and climate selection in all three presets. A real noise-world test also generates Calanchi chunks through the complete terrain and decoration pipeline.
