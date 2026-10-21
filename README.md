# Minecraft Redux

## Setup

For setup instructions, please see the [Fabric Documentation page](https://docs.fabricmc.net/develop/getting-started/creating-a-project#setting-up) related to the IDE that you are using.

## License

The original project template is available under CC0. The Nautilus port and its
assets have separate, restrictive terms; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Nautilus

Nautiluses spawn in oceans, 5–25 blocks below sea level. Use the Creative spawn
egg or `/summon minecraft-redux:nautilus` to spawn one directly.

Feed an adult pufferfish or a pufferfish bucket to tame it. Fish heal tamed
Nautiluses and allow them to breed; fish buckets return a water bucket. Babies
grow normally and inherit their tamed parent's owner. Nautiluses dry out on land.

Sneak-interact with your tamed adult to open its saddle and armor inventory.
Interact to mount, steer with movement controls and your view, and hold/release
jump to dash. Riding grants Breath of the Nautilus, which prevents drowning.

Copper, iron, gold, and diamond Nautilus armor can be found in buried treasure,
ocean ruins, and shipwreck chests. Upgrade diamond armor with a netherite ingot
and upgrade template in a smithing table. Shears remove equipped armor.

Zombie Nautiluses can spawn as mounts for adult, trident-wielding Drowned
outside river biomes (50% chance for qualifying natural/structure spawns).
Warm oceans select the coral variant. They share taming, riding, saddle, armor,
and breathing protection with normal Nautiluses, but cannot breed or become
babies. They survive on land and burn in sunlight unless wearing body armor.

Use `/summon minecraft-redux:zombie_nautilus`, its Creative spawn egg, or
`/summon minecraft-redux:zombie_nautilus ~ ~ ~ {variant:"minecraft:warm"}`
for the coral variant.

Run `./gradlew build` to compile, package, and run the server GameTests.

## Bat visuals and Dried Ghast

Minecraft 1.21.1 already supplies the updated bat model, texture, and flying and
resting animations. Redux uses those built-in visuals.

Dried Ghasts generate with a 50% attempt chance in Nether fossils in newly
generated chunks. Placement follows VanillaBackport's deterministic fossil
placement rules and requires an empty candidate position. The block is in the
Natural Blocks Creative tab and is available with
`/give @s minecraft-redux:dried_ghast`. It can also be crafted from eight ghast
tears surrounding soul sand.

This is a decorative, waterloggable block. It retains its dry appearance in
water and never hydrates, hatches, or spawns a Happy Ghast.
