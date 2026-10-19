# Palm sand support — Fabric 1.21.1 / Mojang mappings

Apply on top of the working palm-tree implementation.

1. Copy the included src folder into your project root. This adds PalmSaplingBlock
   and replaces PalmTrunkPlacer. If you customized that placer since the previous
   package, merge the two sand-related edits rather than overwriting your changes.
2. In ReduxBlocks.java change ONLY the palm sapling construction to use
   PalmSaplingBlock instead of SaplingBlock. Keep the registered ID, properties,
   and existing TreeGrower pointing to ReduxConfiguredFeatures.PALM.

Your uploaded source has a registerSapling helper used only for the palm. Replace
that helper with the following and rename the palm declaration's helper call
from registerSapling(...) to registerPalmSapling(...):

```java
private static Block registerPalmSapling(String name, Block vanillaCopy, TreeGrower grower) {
    return register(name, new PalmSaplingBlock(
            grower, BlockBehaviour.Properties.ofFullCopy(vanillaCopy)));
}
```

PalmSaplingBlock is in the same package as ReduxBlocks, so no import is needed.
If you now have other tree species using registerSapling, retain the original
helper for those species and add this palm-specific helper beside it.

No changes are needed to models, tags, loot, feature JSON, mixins or datagen.
Do not add sand to the dirt tag: that would affect unrelated plants and trees.
The standard sand tag includes sand and red sand. Modded additions to that tag
are supported too; sandstone is not included by this change.

Build and restart the client:

```powershell
.\gradlew.bat build
.\gradlew.bat runClient
```

Use ./gradlew on Linux/macOS. Datagen does not need to be rerun for this change.

Verification in a clear, well-lit area:
- Plant and bonemeal a palm on sand and red sand. The ground must remain sand.
- Repeat on grass and dirt to check the existing behavior.
- Try sandstone/stone: planting should still be rejected.
- Use /place feature minecraft-redux:palm above sand to check direct generation.
- Block the canopy space: a failed growth attempt must preserve sapling and ground.

The placement predicate and ground preservation logic were reviewed, but this
package was not compiled or run here because Java 21 is unavailable. Existing
registered IDs and saved sapling states are unchanged.
