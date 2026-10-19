# Redux palm tree prototype — Fabric 1.21.1, Mojang mappings

This is an additive source package, not a replacement src folder. Copy the included
src directory into your project root and perform the edits below. Existing recipes,
tags, textures, and registration classes are intentionally not overwritten.

## Shape and scope

- Four lower logs at Y=0..3; upper segment offset one horizontal block at Y=4..7.
- Random north/east/south/west bend. The two segments meet diagonally, matching the prototype.
- Crown at Y=8: 3x3 center and four arms reaching radius 4.
- Plus sign at Y=9; tips hang at Y=7, below the radius-4 leaves.
- The leaf above each hanging tip is retained so all leaves are face-connected.
- Eight logs, 30 leaves; ten blocks tall, nine blocks across the crown.
- Fixed dimensions for this first variant. Codec fields are intentionally empty.
- Normal dirt/grass sapling ground only. Sand planting is not implemented.
- No natural biome spawning yet. Test using the command or a sapling.
- Requires palm_log in the vanilla logs block tag for normal leaf support.

## 1. Register the placer types

In MinecraftRedux.java import:

```java
import com.haugen.redux.worldgen.tree.ReduxTreePlacers;
```

Inside onInitialize(), add this BEFORE ReduxBlocks.register():

```java
ReduxTreePlacers.register();
```

Keep all other registrations, including alligator registration if present.

## 2. Enable constructor invoker mixins

In src/main/resources/minecraft-redux.mixins.json append these names to the
existing `mixins` array (keep any other entries):

```json
"TrunkPlacerTypeInvoker",
"FoliagePlacerTypeInvoker"
```

The mixin config's package must be `com.haugen.redux.mixin`, as in your uploaded source.
These belong in the common mixin config, NOT the client mixin config. They expose
Minecraft's private type constructors; they do not alter tree-generation behavior.
No access widener or Gradle changes are needed for these invokers.

## 3. Connect the sapling

In ReduxBlocks.java add:

```java
import com.haugen.redux.worldgen.ReduxConfiguredFeatures;
```

Replace only the existing palm TreeGrower expression with:

```java
new TreeGrower(
        "minecraft-redux:palm",
        Optional.empty(),
        Optional.of(ReduxConfiguredFeatures.PALM),
        Optional.empty()
)
```

The middle optional selects the regular tree; the other two remain empty.
The rest of your registerSapling call stays unchanged.

## 4. Add configured-feature datagen

Keep MinecraftReduxDataGenerator in the client source set. The supplied worldgen
provider is also under src/client/java/com/haugen/redux/datagen.

Add these imports to MinecraftReduxDataGenerator (omit the provider import if it
already shares that package):

```java
import com.haugen.redux.datagen.ReduxWorldgenProvider;
import com.haugen.redux.worldgen.ReduxConfiguredFeatures;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
```

In onInitializeDataGenerator(), alongside the existing pack.addProvider calls:

```java
pack.addProvider(ReduxWorldgenProvider::new);
```

Add this method inside the generator class, outside its other methods:

```java
@Override
public void buildRegistry(RegistrySetBuilder registryBuilder) {
    registryBuilder.add(
            Registries.CONFIGURED_FEATURE,
            ReduxConfiguredFeatures::bootstrap
    );
}
```

If buildRegistry already exists, add the registration inside it rather than
creating a duplicate method.

## 5. Generate, compile, and test

Windows:

```powershell
.\gradlew.bat runDatagen
.\gradlew.bat build
.\gradlew.bat runClient
```

Linux/macOS: use ./gradlew instead.

Confirm datagen creates:

`src/main/generated/data/minecraft-redux/worldgen/configured_feature/palm.json`

Commit this generated file with the source additions. Do not hand-edit it.

Stand on a clear grass area and run:

```mcfunction
/place feature minecraft-redux:palm ~ ~ ~
```

The supplied position is the bottom log position, immediately above the ground.
Leave at least five blocks horizontally free in every direction and ten vertically.
Then plant a palm sapling on grass/dirt and use bonemeal (several uses may be needed).

Check:
1. Two four-log segments and correct crown dimensions.
2. Several trees show different bend directions.
3. Leaves remain supported while logs are present and decay after all logs are removed.
4. A blocked trunk or canopy prevents growth without replacing the obstruction or
   leaving a partial tree. A failed sapling attempt should restore the sapling.
5. Existing recipes, loot, and other features still work.

## Validation status

Geometry checked independently for all four orientations: log count, crown bounds,
leaf connectivity and maximum support distance. Java API signatures reviewed against
1.21.1 references. This package has NOT been compiled or run in Minecraft: the creation
environment has no working Java 21 runtime. Run the commands above before merging.
