# Redux plants patch

This is a source patch for the supplied Redux(2).zip, not a complete replacement project or a compiled mod. It adds golden grass, coconuts, tumbleweeds, prickly pear, flowering cactus, and grapevines. It uses your supplied cactus/tumbleweed textures and models and the coconut Blockbench geometry and texture.

## Install on Windows

1. Close Minecraft and stop Gradle tasks. Extract this ZIP into `C:\Projects\Minecraft Redux` so it contains `Redux-Plants-Patch\Install-Plants.ps1`.
2. Open PowerShell in the Minecraft Redux project folder.
3. Preview or install:

```powershell
# Preview (no changes)
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\Redux-Plants-Patch\Install-Plants.ps1 -Project .

# Install
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\Redux-Plants-Patch\Install-Plants.ps1 -Project . -Apply

# Regenerate data, then launch
.\gradlew.bat runDatagen
.\gradlew.bat runClient
```

The installer needs no Python. It backs up every existing file it replaces/removes into a dated `redux-plants-backup-*` directory and automatically rolls back if copying fails. Local changes produce warnings and are backed up; they do not block installation. Review/merge those backups if you changed the same Java files after supplying the archive. You can alternatively copy `files\src` over your project's `src` manually, then delete the three obsolete coconut models listed in `manifest.json`.

To undo, close the game and run (substitute the actual backup folder):

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\Redux-Plants-Patch\Restore-Plants.ps1 -Project . -Backup .\redux-plants-backup-YOUR-BACKUP-NAME -Apply
```

Generated output is included. The patch extends the existing DataGen providers and registry bootstraps. It preserves the existing DataGen entrypoint and palm outputs. It does not change Gradle configuration or the Friends & Foes module.

## Gameplay

| Plant | Behavior and survival access |
| --- | --- |
| Golden grass | Generates in new plains, sunflower plains, and windswept hills terrain. Shears collect the shrub; breaking has a 1/8 chance of dropping grape seeds. Plant on dirt, sand, farmland, terracotta, or red sandstone. |
| Coconut | Place the existing coconut item on a palm trunk. Three growth stages; bonemeal supported. Right-click mature fruit to collect 1-3 coconuts and reset growth. Coconuts are edible. Newly generated palms can have mature fruit below the crown. Existing palms can be planted manually. |
| Tumbleweed | Generates in new desert/badlands terrain. Decorative stationary shrub using your model. Shears collect it; other tools yield 1-2 sticks. It does not roll or animate. |
| Prickly pear | Generates in new desert/badlands terrain, using your two paddle models. Four growth stages and bonemeal support. Right-click mature plants for 1-2 edible fruit, leaving the plant to regrow. Break to collect the plant. Place on sand or cactus. It damages living entities touching it. |
| Flowering cactus | An additional small cactus using your pink/orange flower models, with the same growth and harvest behavior as prickly pear. Player placement randomly selects a variant. |
| Grapevine | Plant grape seeds on farmland; eight growth stages, vanilla crop light/water rules, and bonemeal support. Right-click mature vines for 2-3 grapes and reset to age 3. Breaking mature vines drops grapes and seeds. Craft one grape into one seed. |

World generation additions affect newly generated chunks. Crop growth follows normal random-tick rules. Golden grass and grapevines use vanilla textures; mature grape bunches and prickly pear fruit use simple native cuboid models with vanilla colored textures. Replace these individual models/textures later if desired. Coconut item artwork retains your existing item icon.

## Code and asset layout

- `src/main/java/com/haugen/redux/plant/ReduxPlants.java`: block/item registration and creative tabs.
- `src/main/java/com/haugen/redux/plant/ReduxPlantFeatures.java`: plant patches and biome placement.
- `src/main/java/com/haugen/redux/block/`: CoconutBlock, DryShrubBlock, GrapevineBlock, PricklyPearBlock.
- `src/main/java/com/haugen/redux/worldgen/tree/PalmFoliagePlacer.java`: coconut clusters on generated palms.
- `src/client/java/com/haugen/redux/client/MinecraftReduxClient.java`: cutout rendering and plant colors.
- Existing `src/client/java/com/haugen/redux/datagen/` providers: blockstates, loot, recipes, translations, tags, worldgen export.
- `src/main/resources/assets/minecraft-redux/models/block/`: hand-authored/converted plant geometry. DataGen references these models rather than overwriting them.
- `src/main/resources/assets/minecraft-redux/textures/block/desert_plants/`: your cactus/tumbleweed textures.
- `src/main/resources/assets/minecraft-redux/textures/block/coconut.png`: your coconut model atlas.
- `src/main/generated/`: generated resources, included for installation.

The existing `minecraft-redux:coconut` ID and its `age`/`facing` properties are retained. Coconut quarter-turn rotations were baked into Java cuboids with remapped face UVs because 1.21.1 does not support the Blockbench file's newer multi-axis element rotations.

## Validation and remaining checks

All root main/client Java sources compiled against Minecraft 1.21.1 Mojang mappings and the project's Fabric API version, with Fabric access wideners applied. A headless fixture executed the actual model, loot, language, recipe, and tag providers and serialized the new configured/placed features through Minecraft codecs. It checked 12 coconut states, 8 grapevine states, 8 cactus states, 10 block loot tables, and 8 worldgen entries. Minecraft's block-model parser accepted the supplied/converted models. All custom asset references resolve; existing palm resources and the original DataGen entrypoint are retained.

A full Gradle build and interactive game launch were unavailable here because the Gradle distribution/dependency download could not complete. PowerShell scripts were reviewed but not executed in this Linux environment. After installation, run the commands above and check the following in a test world:

```mcfunction
/give @s minecraft-redux:golden_grass
/give @s minecraft-redux:tumbleweed
/give @s minecraft-redux:coconut
/give @s minecraft-redux:prickly_pear
/give @s minecraft-redux:flowering_cactus
/give @s minecraft-redux:grape_seeds
/give @s minecraft:bone_meal 64
/give @s minecraft:shears
```

Place coconut on palm logs, cactus on sand, seeds on farmland, then bonemeal and harvest each. Check growth-state appearance, both cactus variants, shears drops, and coconut facing on all four sides. Explore new desert/plains chunks to check generation density.
