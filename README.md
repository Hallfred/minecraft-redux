# Minecraft Redux

Minecraft Redux is a "total" overhaul designed to emulate the feeling Minecraft had back in the day (the so-called Golden Age, as termed by some).
This includes the removal and addition of content to fit the mysterious and lonely vibe of the game, changes in world generation, progression, and more.

The client bundles [Sodium](https://github.com/CaffeineMC/sodium) 0.8.13 for Minecraft 1.21.1 as a separate nested mod, retaining its license inside the bundled JAR. Sodium is client-only and is ignored by dedicated servers.

For development, reload the Gradle project and launch the IDE's **Minecraft Client** configuration, or run `./gradlew runClient`. The pinned Sodium dependency is loaded automatically; no manual installation in `run/mods` is needed. Update `sodium_version` in `gradle.properties` to change both the development and bundled versions.

