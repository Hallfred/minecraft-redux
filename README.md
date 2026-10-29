# Minecraft Redux

## Food, hunger, and fishing

The food and fishing subset of [Matcha Flavoured by Klei Wright](https://github.com/kleiwright/matcha-flavoured)
is adapted from the pinned 26.2 source revision recorded in
`src/main/resources/redux/matcha/food-and-fishing.json`. Imported materials and
their adaptations use CC BY-NC-SA 4.0; see `NOTICE.md` and `licenses/`.

Food heals and grants effects. Hunger depletion, starvation, the hunger bar,
and natural regeneration are disabled. Meals can always be eaten, including at
full hunger. Each meal retains its healing independently, while longer intrinsic
effects use ordinary status effects. Hunger prevents healing on Normal and Hard;
the HUD shows its remaining duration. Milk bottles clear all effects; bread and
other cleansing foods clear harmful effects. Containers return after consumption.
Vanilla chorus fruit still teleports and placed cake slices heal.

The catalog includes 47 fish species and axolotl catches, twelve fishing regions, food ingredients,
prepared dishes, and 149 recipes. New items use real `minecraft-redux` registry
IDs. Existing bass, catfish, and cooked eggs retain their IDs. Recipes unlock in
the recipe book; ingredients and meals appear in the food creative tab. Tomatoes
can be made from beetroot. Three seeds make flour, which leads into dough and
the prepared dishes. Craft a book with cod to obtain the Angler's Almanac.

Fishing selects species using biome and climate, including Redux biomes, with a
temperate freshwater fallback for unlisted biomes. Stars and catch sounds indicate
rarity. Vanilla fishing luck, treasure, junk, and the open-water treasure requirement
remain in effect. Pufferfish requires its own cooking recipe.
Creaking Fish live in Redux's Ancient Forest because 1.21.1 has no Pale Garden;
rare axolotl catches in lush caves use the vanilla axolotl bucket.

Run `./gradlew runDatagen`, then `./gradlew build` separately. Datagen generates
the food recipes, recipe unlocks, fish loot tables, tags, item models and names
from the checked-in catalog, with no upstream checkout or network access required.
To refresh the import deliberately, compare the catalog and imported assets with
the pinned upstream revision, update attribution as needed, and run datagen again.
Unused, incompatible spawn mechanics and gamerule inputs are preserved outside
packaged resources in `reference/matcha-26.2/`.

Authored and generated tag contributions are merged by `ReduxDataProvider` and
packaged once. Other duplicate resources remain build errors so conflicts stay
visible. GameTests in `FoodAndFishingGameTests` cover recipe loading, recipe book
unlocks, food consumption, repeated meal healing, hunger, cleansing, containers,
regional catches, and the guide.

## Plains villages

`structure_template_replacements` in `src/main/resources/redux/worldgen-removal.json`
maps vanilla village pieces to the uploaded Redux templates. Replacements retain
their original selection weights and processors in normal and abandoned plains villages.
The blacksmith replaces the vanilla weaponsmith, and all four town centers use the
uploaded replacements. Unmapped house templates, including the four large houses
and second large farm, become additional choices automatically. The big temple
connects through a generated road approach because it exceeds vanilla building lot sizes.

Datagen derives buried foundation depths from each template's entrance height.
When editing templates, run `./gradlew runDatagen`, then `./gradlew build` separately.
Village GameTests discover the current uploads and check that every template occurs
in generated layouts. They compare all replacement weights and processors with vanilla,
generate villages from every normal and abandoned town center, verify abandoned child
pools, and check that the large house's basement survives placement.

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
wolf and fox hunting, illager hostility, and peaceful golem behavior.
Predator prey lists live in `data/minecraft-redux/tags/entity_type`.

Validate the interactions with `./gradlew runGameTest` and build with `./gradlew build`.

