# Minecraft Redux

Minecraft Redux is a "total" overhaul designed to emulate the feeling Minecraft had back in the day (the so-called Golden Age, as termed by some).
This includes the removal and addition of content to fit the mysterious and lonely vibe of the game, changes in world generation, progression, and more.

The client bundles [Sodium](https://github.com/CaffeineMC/sodium) 0.8.13 for Minecraft 1.21.1 as a separate nested mod, retaining its license inside the bundled JAR. Sodium is client-only and is ignored by dedicated servers.

Redux's [graphical presentation](docs/graphics.md) combines warm and cool vertex-style lighting with richer contrast, adaptive vibrance, subtle bloom and a smooth grazing-angle haze over water. Each effect can be tuned in the client atmosphere configuration.

Biome decoration is composed from [reusable terrain and vegetation features](docs/biome-features.md), with an inventory, categories, and migration table for the former combined biome features.

[Tundra and Lichen Woodlands](docs/tundra.md) add exposed deepslate, iron-bearing basalt, autumn-colored moss and shrubs, and a sparse lichen-covered taiga transition.

[Calanchi](docs/calanchi.md) brings pale, rolling badlands with golden grass, scattered oaks and cypresses, small woodland stands, and broad freshwater springs.

For development, reload the Gradle project and launch the IDE's **Minecraft Client** configuration, or run `./gradlew runClient`. The pinned Sodium dependency is loaded automatically; no manual installation in `run/mods` is needed. Update `sodium_version` in `gradle.properties` to change both the development and bundled versions.

Atmosphere tuning in the IDE uses the defaults in `AtmosphereConfig.java`; edit them and relaunch the client. Use `./gradlew runClient -PatmosphereUseConfig=true` to test saved properties instead. Installed clients use their saved atmosphere configuration normally.

Gradle manages the Node.js runtime used by advancement generation. A global Node installation is unnecessary. The first `runDatagen` or build downloads the pinned runtime; later runs reuse its cache, including after `clean`.

