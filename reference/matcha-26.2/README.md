# Unused Matcha inputs

These files were present as uncommitted imports during merge preparation. They
are preserved here instead of packaged as Minecraft 1.21.1 resources.

The spawn mechanics reference missing `matcha:` predicates and functions,
including dungeon detection and camel husk jockeys. Their predicates use a newer
schema, the hostile entity tag includes the unavailable `minecraft:parched`,
and the gamerule names do not match 1.21.1. No load or tick tag in this project
invokes these functions. The food and fishing implementation uses Java hooks.

Port these files deliberately before moving them back into `src/main/resources`.
Preserving the originals here avoids silently enabling additional spawn rules,
dragon rewards, or world gamerules as part of the food and fishing integration.

Upstream: Matcha Flavoured by Klei Wright, revision
`8728d9acfc7b7e6357a367ac8fe244dccba858f0`. See the root `NOTICE.md` and
`licenses/Matcha-Flavoured-CC-BY-NC-SA-4.0.txt` for attribution and license.
