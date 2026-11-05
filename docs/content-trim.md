# Content cleanup

Palm and Cypress door inventory models use their dedicated uploaded item sprites.
Carved Marble (the chiseled marble decoration) and its recipes are removed.

Ash is a single harmless layered block. Charred Forest generation places only
Ash, with no hot variant, contact damage, cooling logic or smoke effect. The
layers retain their existing thickness and persist in sunlight.

Prickly Pear's plant, fruit, models, drops and biome generation are removed.
Coconut's crop, item, models, drops and palm fruit decoration are removed. Their
food definitions are also deleted so the food initializer cannot recreate them.
Palm tree trunks and foliage continue to generate in all four variants.

The food catalog no longer registers Toadstool, regular or Warped Stroganoff;
Braised Toadstool or Mushroom; Baked Apple or Golden Apple; Apple Empanada;
Apple Cinnamon Oatmeal; French or Honied French Toast; Pickled Carrots, Golden
Carrots or Potatoes; Mushroom Pizza; Pumpkin Empanada or Baked Pumpkin;
Pickled Red Mushrooms (formerly displayed as Pickled Toadstools), Warped Fungus
or Crimson Fungus; Bubbling Mead; Canned Apples or Golden Apples; or Pumpkin Jam.
Their textures, item models, recipes, recipe advancements and translations are
removed. Bokguk and Pickled Mushrooms use regular Brown Mushrooms, and Gilded
Empanada uses a Golden Apple, so these remaining foods are still craftable.

Ancient Forest keeps the same giant-tree algorithm, including its large canopy,
trunk dimensions, branches and buttress roots. It now places regular Oak Logs and
Oak Leaves; the former Ancient Log and Ancient Leaves blocks and assets are
removed. The giant trees can be harvested as ordinary oak.

Run `gradlew.bat clean runDatagen`, then `gradlew.bat runGameTest build` after
changing this content. The tests cover absence from registries, harmless thin and
full Ash layers, large oak canopies and roots on slopes, and palm generation.
