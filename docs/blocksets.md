# Building sets

Palm and Cypress each provide logs, planks, stairs, slabs, fences, fence gates,
doors, trapdoors, buttons and pressure plates. Existing tree logs, leaves and
saplings keep their registry IDs. Cypress logs now craft into Cypress planks.

Both woods use their uploaded textures in `textures/block/palm/` and
`textures/block/cypress/`. Shapes reuse the corresponding plank texture; doors
and trapdoors use their dedicated textures. Door item icons use the uploaded
`textures/item/palm_door.png` and `textures/item/cypress_door.png` sprites.

There are no material-specific boat or sign textures. Five Palm or Cypress
planks in the boat pattern produce an Oak Boat. Six planks and a stick produce
three Oak Signs; six logs and two chains produce six Oak Hanging Signs. The Oak
Boat combines with a chest to make an Oak Boat with Chest. Generic plank-tag
recipes also accept both woods for sticks, chests, crafting tables and tools.

Marble and Marble Bricks have stairs, slabs and walls. The uploaded decorative
textures supply Marble Pillars and Marble Capstones. Pillars and
capstones can be oriented along any axis. Existing `marble`, `marble_bricks` and
`marble_pillar` IDs and their worldgen references are preserved.

Limestone, Cobbled Limestone and Limestone Bricks each have stairs, slabs and
walls, plus a separate Carved Limestone block. Spring Limestone can be stonecut
into ordinary Limestone; existing springs keep their behavior. All masonry
shapes have crafting and stonecutting recipes. Stonecutting produces two slabs
per block. Decorative blocks can be cut from the corresponding raw stone.

Building sets are included in creative inventory, material/mining tags and
translations. Double slabs drop two items and a door drops one item for its
lower half. Jungle building shapes in generated structures now use the new
Palm shapes; untextured signs continue to use Oak.

Run `gradlew.bat clean runDatagen`, then `gradlew.bat runGameTest build` after
changes. Datagen validates model parents and texture references.
`BlocksetGameTests` exercises crafting, Oak fallbacks, stonecutting and drops.
