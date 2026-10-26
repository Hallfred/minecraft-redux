# Minecraft Redux

## Mob interactions

Villagers detect adult alligators within 12 blocks through their normal hostile
sensor and panic behavior. Wandering traders also flee alligators and the new
illagers. Baby alligators and peaceful mobs do not trigger this fear.

| Relationship | Behavior |
| --- | --- |
| Alligators and prey | Livestock and fish flee adults; alligators can attack villagers in water and defend their nests. |
| Maulers and small animals | Chickens, rabbits, and lizards flee exposed maulers. Maulers hunt small slimes and baby zombies, leaving larger ones alone. |
| Fish and aquatic predators | Fish avoid catfish, alligators, and barnacles according to the predators' prey tags. |
| Nautiluses and barnacles | Barnacles avoid nautiluses; nautiluses recognize barnacles and ocean creepers as aquatic threats. |
| Penguins and ocean threats | Penguins avoid drowned, pufferfish, barnacles, and ocean creepers through their brain's avoidance memory. |
| Iron golems and wildlife | Golems defend villagers and players against attacking alligators, maulers, and vultures, leaving resting wildlife alone. |

Other existing behaviors remain in place, including bee/moobloom interactions,
wolf and fox hunting, illager hostility, tortoise hiding, and peaceful golem behavior.
Predator prey lists live in `data/minecraft-redux/tags/entity_type`.

Validate the interactions with `./gradlew runGameTest` and build with `./gradlew build`.

