# Minecraft: Growth of the Soil

Definitive design direction · Fabric / Minecraft 1.21.1 · Consolidated 3 December 2026

## 0. Reading this document

This revision supersedes the rough thematic draft and the pre-iteration design. It consolidates the accepted decisions from the iterative singleplayer design exercise. The companion `IMPLEMENTATION_PLAN.md` defines delivery order and verification. The existing `minecraft-redux` technical namespace is not a player-facing identity and must not be renamed casually.

- **Confirmed:** agreed gameplay direction, not necessarily implemented.
- **Prototype:** a proposed realization or balancing hypothesis; test before adopting.
- **Open:** a material design question; do not silently settle it in code.
- **Deferred:** accepted direction for later work, or explicitly parked candidate as indicated.

Unless marked otherwise, feature descriptions express the intended direction. Exact numbers, recipes, radii, spawn rates, names not explicitly accepted, and implementation methods remain provisional. An illustrative example is not authorization to add a feature. The latest decisions override older conflicting proposals. Source status is separate from design status; see §16.

## 1. Vision and identity

Growth of the Soil is an alternative direction Minecraft itself could have taken: the atmosphere, simplicity and discovery of early Minecraft, combined with meaningful new capabilities and a more coherent world. It draws on Hamsun's themes of cultivation and attachment to the land, ancient folklore and architecture (including inspiration from ancient Judaism and early Christianity), and the geographical storytelling of Elden Ring. These are creative inspirations, not literal religion, scripture, factions, named mythology or a prescribed narrative.

The world is recognizable but not fully understood by veteran players. A clearing becomes a farm, shelter becomes home, and expeditions bring back materials and knowledge that change what the player can do. Peaceful pastoral landscapes contrast with darkness, vast geological formations, ruins and rare supernatural encounters.

### Five design pillars

- **Habitation:** tangible reasons to establish, develop and return to a home, without a settlement level or ownership system.
- **Discovery:** learnable geography, meaningful exploration and new rules to discover.
- **Mystery:** consistent but unexplained phenomena, rare encounters, ancient architecture and silence rather than explicit lore.
- **Creativity through restraint:** versatile primitives, a curated palette, meaningful relationships, no automatic full families or dedicated furniture when ordinary blocks suffice.
- **Meaningful progression:** broaden capabilities and understanding, not merely statistics. Optional objectives need not imply optional world mechanics. New content may fundamentally change ordinary play.

### Design rules

One Minecraft: no mod/Redux labels or distinction between inherited and new content in player-facing presentation. Use simple native-style names, models, textures, sounds and particles. No RPG rarity colors, classes, skill trees, mana, experience replacement currency, quests, global magic meter or mandatory checklist. No explanatory tooltips, lore lines, chat/action-bar hints or new objective HUD by default. Normal item names, ordinary interfaces, accessibility feedback and existing diagnostic tools are appropriate.

Prefer interactions involving existing materials and ordinary world objects. Little to no machinery or industrial multiblocks; the small Hearth and existing portals/beacons are deliberate environmental constructions. Conventional redstone remains legitimate. Avoid forcing every feature to connect to every other feature; aesthetics, wildlife and atmosphere are valid purposes in their own right.

## 2. Survival and the expected playthrough

The following is a plausible route, not an enforced timeline. Activities overlap and can occur in different orders. No advancement gates crafting or chunk generation.

| Stage | Typical activities and discoveries |
|---|---|
| First day | Wood, reliable flint, stone tools, temporary shelter, campfire, food; no easy permanent bed |
| Establishment | Clay, Hearth, fired bricks, furnace, iron, crops and improved shelter |
| Early metallurgy | Steel, shears, wool/cloth, permanent bed; copper/gold and Black Bronze |
| Regional travel | Villages, old paths, hermits/traders, silver, maps, regional resources, specialized equipment |
| Ancient world | Ossuary, Censer, Ancient Bell, Clay Golem, Hollow, amethyst, petrified organisms, Grove |
| Extraordinary fire | Abbey, Ember, first Nether portal, transformed Hearth |
| Nether | Rot, Black Salt, Blaze Cinder, new cultivation and restoration possibilities |
| Advanced pursuits | Deep mining, diamonds, Titanium, Chateau/Lich, Wither/Beacon, Netherite |
| End | Blaze Powder, Eyes of Ender, Stronghold, outer islands, Farlanders, Ender Quartz, Dragon |
| Long-term play | Building, cultivation, experimentation, exploration, settlements and transport infrastructure |

The hard dimensional dependencies are substantially shorter: Abbey → Ember → obsidian portal → Nether Fortress/Blaze Cinder → transformed Hearth → Blaze Powder → Eyes of Ender/Stronghold → outer End → Dragon. Obsidian and Ender Pearls must have viable acquisition routes. Neither the Lich, Wither, Clay Golem, Hollow, village trading nor Titanium is mandatory for reaching the Dragon. Discovering a structure early is not itself a progression skip.

### 2.1 Tools, fire and night

Flint is required for stone tools. Breaking gravel with a shovel reliably yields flint; exact loot behavior (including Silk Touch, Fortune and gravel conservation) is a balancing/implementation detail. Wooden tools remain accessible. Avoid repeated gravel-breaking as an opening grind. Ensure starting regions supply gravel, clay, wood, food and stone. Stone recipes should remain recognizable.

Campfires are available before iron and provide cooking, illumination and deterrence against selected monsters. Zombies can overcome fire avoidance in groups; reconcile earlier threshold logic (up to three flee, four or more advance was the earlier prototype), not a universal invulnerability radius. Ordinary torches illuminate rather than acting as equivalent campfires. Fire must be obtainable without furnace products; no primitive ignition minigame is required.

### 2.2 Health, food and sprinting

Remove hunger, hunger HUD, starvation, hunger-based automatic healing and exhaustion-based sprint restrictions. Retain sprinting. Food heals finite amounts gradually; distinguish foods through recovery amount and duration. There is one active food-healing process; additional meals extend/queue recovery without multiplying healing rate. Damage does not inherently cancel recovery (prototype default); healing respects current maximum health. Define full-health eating, queue limits, effects, death and difficulty behavior before release. No nutrition or saturation replacement meter.

Keep a compact food catalogue: ordinary breads, meats, soups/stews and worthwhile regional produce. Preserve distinctive foods where they contribute to identity; do not create a complete recipe family for each fruit. Farming supports recovery without being compulsory. Potions remain a distinct source of exceptional capabilities and immediate healing.

### 2.3 Beds and textiles

Sheep do not drop wool when killed; shearing is the reliable source. Preserve meat, breeding and wool regrowth. Steel shears exist in the inspected snapshot. Permanent beds require two cloth plus other recipe ingredients (exact recipe open). Cloth has uses in beds, Glider, Padded Shield and Elytra repair (or another existing suitable repair resource). Wool-based renewable cloth is the leading recipe candidate; rare zombie cloth provides an alternate route. Audit string/wool recipes, structures, trades and decorative sources without banning every legitimate shortcut.

Straw beds are consumed after use, advance only part of the night and do not set respawn. Exact time advance and repeated-use behavior require testing so they cannot cheaply erase the entire opening night. Ordinary permanent beds retain familiar respawn and full-night sleep behavior. Remove Phantoms and sleep-deprivation punishment; replace phantom-dependent recipes and repairs coherently.

## 3. Hearth, fire and material processing

### 3.1 Ordinary Hearth

A Hearth is a specific small stone circle around a fire, using ordinary building materials, with a simple inventory interface. It is a deliberate investment in a place, not a machine chain. A seven-block 3×3 ring with a cardinal opening is an illustrative candidate, not the approved exact pattern. Validate rotations, allowed stone types, access, surrounding blocks and ignition before finalizing. It must work before iron, furnace, charcoal requiring a furnace, or fired clay. Ordinary campfires remain useful.

The Hearth fires clay into bricks and supports cooking, fuel/charcoal processing where justified, and renewable ash as a combustion byproduct. Furnaces require fired bricks. The Hearth offers stronger monster deterrence than an ordinary campfire, with counterplay. Clay becomes useful in early masonry, terracotta, ordinary vessels and later animation; reuse existing pots where sensible instead of adding a catalogue of containers. Ash has modest agricultural value and configures a Censer. Exact yield and growth effects are prototypes; avoid replacing bone meal entirely.

Maturation is cosmetic only: soot, weathering, moss or subtle flame appearance. No age-based throughput, protection, settlement buffs or crafting permissions. Store state without overwriting player-selected materials or requiring player presence; no forced chunk loads. Abandoned shelters provide environmental construction examples.

### 3.2 Extraordinary fire and transformed Hearth

The rare Abbey contains a restorable signal brazier. Restore it and ignite with ordinary fire; no Ancient Bell or Nether material is required. It produces renewable **Embers**. The exact restoration pattern and production rate are open. Nearby portal remnants and audiovisual responses teach its relationship to obsidian.

Applying an Ember to an ordinary valid Hearth transforms its flame. The transformed Hearth retains ordinary functions, renewably produces Embers and enables additional material transformations: relighting Blaze Cinders into Blaze Powder, restoring Netherite durability. No generic processing speed bonus or additional consumable Ember per Cinder is required. Avoid circular dependencies. Losing a Hearth or Ember must be recoverable via another Abbey or transformed Hearth.

## 4. Materials, mining and equipment

| Material | Identity |
|---|---|
| Wood / Stone | Primitive tools; stone requires flint |
| Copper | Utility, decoration, alloying; no industrial plumbing/wiring |
| Iron | General equipment, shields and steel feedstock |
| Steel | Specialized tools and precision components, not full armor/tool tier |
| Silver | Specialized spectral combat, not full equipment tier |
| Gold | Fragile, receptive to enchanting; Black Bronze constituent |
| Black Bronze | Copper + gold alloy; intermediate tier and first durable broadly enchantable equipment |
| Diamond | Rare pinnacle of enchantable equipment |
| Titanium | Highest raw physical performance and durability; no enchantments |
| Netherite | Non-enchantable, fire-resistant dropped items, familiar knockback identity, renewable Hearth restoration |

Relative primary path: Wood → Stone → Iron → Black Bronze → Diamond → Titanium or Netherite. These are not necessarily upgrade ingredients. Gold, silver and steel are side roles. Black Bronze uses copper and gold; blast furnace is the preferred existing station, with ratios and processing interface open. Steel retains the existing iron/blast furnace route unless reconciliation warrants a change. No full silver/steel families.

Iron is not intended to be broadly enchantable, consistent with Black Bronze's identity; exact exceptions and steel/silver compatibility remain open. Gold remains enchantable. Diamond, Titanium and Netherite are parallel viable pinnacle choices: utility enchantments versus physical performance versus exceptional maintenance. No weight/heat-suit system. Titanium ore is concentrated in exceptionally dangerous deep areas (exact generation and processing open); do not introduce unnecessary intermediate powders/plates. Netherite upgrades require a Smithing Table in range of an active Beacon, using appropriate upgrade materials. Exact template/beam/range rules remain open. Restore damaged Netherite in a transformed Hearth without additional Netherite ingots or XP; no passive regeneration.

Iron and coal accessible in shallow caves; diamonds significantly rarer, concentrated at depth and absent from chest loot. Increase deep lava/terrain danger without ambient heat damage. Audit mining levels and ore access for circular dependencies, loot and trades for skips. Silver gear may replace some chest rewards. No requirement to craft every tier.

### 4.1 Combat equipment and specialized tools

| Item | Intended role |
|---|---|
| Sword | General melee; retain existing sweeping behavior as default (no Claymore) |
| Spear | Reach/mounted combat; preserve existing backport and reconcile balance |
| Axe | Tool and slow impact weapon, including shield interactions |
| Mace | Preserve momentum attack; acquire without Trial Chambers (Ossuary/underground loot candidate) |
| Silver Sword | Effective against spectral beings, less competitive against ordinary enemies; silvering iron is a recipe candidate |
| Trident | Exceptional maritime weapon, Sunken Temple source; remove drowned drops if exclusive route implemented; preserve Loyalty/Riptide |
| Bow / Crossbow | Familiar general ranged and prepared-shot roles |
| Compound Bow | Precision, higher projectile velocity and flatter trajectory, not just damage |
| Shield | Partial mitigation of correctly blocked attacks; fraction open |
| Padded Shield | 100% of normally blockable damage when correctly used; cloth, reinforcement and rare physical template; directional/attack limits retained |
| Mattock | Versatile expedition tool: selected soil, roots, soft stone and cultivation; not superior to every specialist |
| Scythe | Small-area mature crop harvest without replanting (3×3 prototype) |
| Shears | Wool and vegetation; steel route |
| Glider | Mid-game controlled descent, distinct from Elytra; cloth and lightweight frame candidate |
| Dogwhistle | Recall nearby owned tame wolves by navigation, not teleportation; sitting behavior/range open |

No Claymore or Snow Shovel; consolidate the latter into shovel/mattock. Avoid stamina, elaborate combat combos and equipment classes. Padded Shield template in military ruins (Manor/Citadel) is a candidate, not finalized placement. Specialized gear uses ordinary crafting by default except demanding upgrades. Trident and Mace renewability and exact acquisition need testing before removing old sources.

## 5. Crafting, workstations and knowledge

Knowledge-based crafting: valid recipes work regardless of discovery or advancement. Retain a reduced recipe book for conventional crafting; it is a convenience, not permission, and does not explain supernatural interactions. Exact visibility thresholds are open. Unusual recipes can be suggested by finds or visual examples. Physical templates may remain ingredients for demanding upgrades, not invisible permission flags.

Retain crafting table, campfire, furnace, blast furnace (demanding metallurgy/alloys), smithing table, anvil, grindstone, enchanting table, brewing stand, loom, stonecutter and cartography table. Add Hearth and Censer; expand Beacon. Remove Smoker and redistribute cooking. Remove Fletching Table unless a distinctive mechanical function is established; resolve profession/workstation conflicts before removal. Grindstone remains for disenchanting and removing selected surface treatments, not full tarnished restoration. No dedicated furniture, industrial processors or enchanting essence station.

## 6. Enchanting, brewing and maintenance

### 6.1 XP and deterministic enchanting

Remove XP, orbs, bar, rewards and requirements across survival, including mining, mob kills, breeding, fishing, furnaces, trades and custom systems. No replacement experience currency. Coordinate removal with enchanting and repair; do not leave broken interim gameplay in a released milestone.

Enchanting uses equipment (or optional book) + Lapis Lazuli or Ender Quartz + enchantment-specific physical catalyst. Bookshelves limit available levels. Identical valid input/setup yields a predictable result; preview and resource transaction must be reliable. Direct equipment enchanting remains possible; enchanted books are optional storage, loot and transfer through anvil. Enforce material compatibility across table, books, anvil, loot and any other survival source. Wood/stone, Titanium and Netherite cannot be enchanted; iron direction above. No random rerolls. Ender Quartz replaces lapis and enables up to two additional levels beyond normal maximum, with explicit per-enchantment caps and balance exceptions. No repeat-application exploits.

Remove most generic damage, protection and speed bonuses; retain functional enchantments. Sharpness, Efficiency, Power, Protection and Smite are review/removal candidates; do not treat every named candidate as a finalized deletion. Retain useful capabilities such as Silk Touch, Fortune, Unbreaking, Fire Aspect, Knockback, Looting, Respiration, Aqua Affinity, Frost Walker, Depth Strider, Feather Falling, Thorns, Loyalty, Riptide, Channeling and Multishot, subject to compatibility and balance. Mending is explicitly removed. Review Bane of Arthropods, Density, Breach, Wind Burst and all remaining enchantments individually. Higher-level Fortune and protection formulas require particular care.

Prototype catalyst examples: Blaze Powder → Fire Aspect; feather → Feather Falling; prismarine crystals → Respiration; rabbit's foot → Fortune; Lich catalyst → Leeching. Exact mappings, cost, level selection, bookshelf thresholds and incompatible combinations are open. Reuse existing materials rather than dedicated essences. Lich catalyst is reusable (medium remains consumable); do not force boss farming. Define reusable catalyst recovery and loss policy.

### 6.2 Healing, brewing and supernatural effects

Retain Brewing Stand, bottles, Nether Wart and Blaze Powder progression. Potions offer exceptional abilities: immediate health, regeneration (balance with food), fire resistance, water breathing, night vision, invisibility, slow falling, speed and ordinary harmful effects. Generic Strength and redundant/Trial Chamber-specific effects are review candidates, not automatic removals. Preserve tipped arrows where useful through existing brewing mechanics. White Root is a renewable Grove plant that promotes environmental restoration and brews a remedy for Siphoning (working name Potion of Restoration). Define milk interaction so ordinary milk does not trivially invalidate the remedy without making supernatural harm arbitrary.

Siphoning temporarily reduces maximum health; communicate through existing hearts. Duration, stacking, minimum health and recovery open. Wraiths/Lich are natural users. Leeching heals when eligible hostile creatures are killed, not on every hit; exclude passive animals and player-created constructs, avoid trivial kill farming, obey current max health and do not remove Siphoning. Exact values and attribution open.

### 6.3 Repairs and tarnished equipment

Anvil: indefinite material-based repair plus iron service cost, no escalating prior-work penalty or XP. Anvil wear may retain iron demand. Define costs, combining, renaming and rare gear repair; invalid operations consume nothing. Grindstone removes enchantments and selected surface treatments. Netherite uses transformed Hearth restoration. Elytra uses cloth or suitable existing resources following Phantom removal. No Mending or passive universal self-repair.

Tarnished equipment is a restorable item property found on old gear in ruins, not a full registry family or automatic aging of player equipment. Reduced durability/effectiveness and discoloration are prototype manifestations. Anvil restores ordinary properties using appropriate materials. A small number of exceptional ancient weapons may have intrinsic properties; no randomized affixes/rarity system. Mace, Trident and an unusual silver weapon are candidates for this restrained catalogue. Ensure migration for existing enchanted gear and removed items.

## 7. Imbuement and environmental influence

These are internal design concepts, not visible magic schools. Brewing changes creatures temporarily; enchanting changes equipment; Imbuement changes physical states/intrinsic matter properties; environmental influence changes surroundings. Use shared rules, not a single universal magic UI.

| Interaction | Examples |
|---|---|
| Exposure | Rot, petrifying amethyst, Censer and Beacon influences |
| Resonance | Ring Ancient Bell, amethyst response, clay animation |
| Direct application | Ember to Hearth/portal, Black Salt to petrified organism or Clay Golem |
| Extraordinary fire | Blaze Cinder processing, Netherite repair |

### 7.1 Censer

A portable inventory item and placeable metal vessel obtained later than the early Hearth (copper/Black Bronze construction or ancient loot candidates). It functions **only while placed**. Once lit, stays lit; right-click with a compatible ingredient to change its persistent local influence, consuming a configuring ingredient once. No ongoing fuel consumption, separate effect menu or mana. One active influence per Censer; identical effects do not stack. Preserve configuration across relocation/extinguishing as preferred behavior; verify exploit and persistence semantics. Distinct restrained smoke communicates the effect.

| Initial ingredient | Purpose |
|---|---|
| Ash | Discourages selected ordinary undead |
| Silver | Repels spectral creatures; powerful bosses may only be partially affected |
| Black Salt | Suppresses Rot and ongoing selected supernatural transformations |

Solid walls obstruct Censer influence; open passages allow it through. Use bounded simplified obstruction/reachability, not simulated smoke physics. Exact radius (5–8 blocks illustrative), door/gap behavior, material cost, boss counterplay and redstone switching semantics require testing. Allow ordinary redstone to switch influence on/off. No portable held aura. Amethyst/Lich catalyst influences are deferred until a distinct use exists.

### 7.2 Ancient Bell and resonance

Rare handheld bell, distinct from the ordinary village bell; right-click rings it. Primarily environmental, explicitly no combat stun, vulnerability, reveal or pacification weapon. Animate nearby inert clay figures directly, with no Censer prerequisite. Amethyst responds with crystalline sounds/particles; extend existing amethyst/sculk vibration mechanics and permit limited conventional redstone integration. No universal key, magic cables, frequency puzzle system, charges or infinite vibration loops. Cooldown/range and response catalogue open. Ancient examples pair bells, amethyst and inert figures to teach their relationship.

### 7.3 Clay Golem

Craftable/discoverable inert Clay Figure + ringing Ancient Bell nearby → Clay Golem. Apply Black Salt to return it to an inert figure; ring again to reanimate. Preserve identity/state appropriately, prevent duplication and allow relocation. Associates with nearest Hearth when animated; absent a Hearth, stays near awakening location (fallback prototype). No ownership/settlement menu or dedicated golem home block.

Domestic companion harvests mature crops, replants, collects produce and provides simple domestic assistance. Prototype depositing in accessible nearby containers, tending ordinary fires with supplied fuel, reacting to Rot and accepting clay repairs. Small carrying capacity, local range, slow activities; no mining, crafting, automatic breeding, upgrades or chunk loading. Do not intentionally industrialize it, but allow emergent player constructions. Differentiate from Copper Golem object interaction and Tuff Golem display.

### 7.4 Petrification

Rare supernatural amethyst formations in Hollows gradually petrify ordinary animals and selected small plants. Reproduce the phenomenon in controlled surroundings once a suitable source is obtained; acquisition/reproduction rules open. Visual stages communicate the change. Preserve entity identity, pose and relevant data in an inert physical state; no statue item per species. Direct Black Salt application restores the organism. Black Salt Censer prevents ongoing transformation but does not automatically reverse completed statues. Breaking a statue destroys the preserved organism (prototype); relocation/collision/transport need feasibility tests. No petrified log family, universal hostile-mob immobilization, boss petrification or permanent player incapacitation. Petrified Badlands may contain atmospheric remnants without new mechanics.

### 7.5 Rot and Black Salt

Rot is a localized environmental transformation with a physical source, associated with Nether crimson growth, decay and susceptible organic matter. Spread is bounded and reversible; removing source stops spread. Stone/masonry and ordinary durable construction remain safe. No global corruption meter, uncontrolled chain spread, offline destruction or compulsory cleansing. Visible ground/vegetation changes and creature behavior communicate danger. Exact source block, eligible targets, spread rates, personal exposure and recovery rules open. Warped vegetation is a candidate resistant counterpart; do not equate every crimson plant with an uncontrolled infection.

Black Salt is a practical Nether mineral, provisionally found near volcanic/barren boundaries. It inhibits selected environmental transformations and responsive organisms, not all magic. Direct application reverses petrification and clay animation; configured Censer suppresses ongoing Rot/petrification. Suppression does not automatically restore completed organisms; Rot recovery is separately defined and may be accelerated by White Root. Ordinary walls contain spread where appropriate. Unrelated influences coexist; identical effects do not stack. Stable enchanted gear, transformed Hearths and portals are not automatically disabled.

**Deferred experiment — expanded Black Salt anti-magic (explicit user note):** Black Salt blocks might temporarily disable enchantments nearby; a player carrying Black Salt might temporarily have their own enchantments nullified. Intriguing strategic tradeoff, but could be unfun by punishing routine transport, looting or carrying a necessary defense. Not an accepted mechanic or implementation requirement. Only prototype separately after core systems work; test reversibility, clear feedback, inventory/storage edge cases, radius, multiplayer griefing, equipment compatibility and whether an opt-in/placed-only approach is preferable. Never delete enchantment data. Default behavior remains the limited environmental suppression above.

### 7.6 Cultivation and the Grove

A rare overgrown Grove offers a simple interaction: clear obstructing roots with ordinary tools, observe recovery and obtain a renewable restorative plant (White Root working name). No meter, perfect timed ritual, mandatory tool tier or irreversible failure. Reproduce growth at home; exact growth requirements open. White Root helps living environments recover after suppression of Rot and provides brewing remedy for Siphoning. It is not required for main progression.

Allow deliberate contained Rot cultivation yielding a few worthwhile resources. Candidate outputs: unusual fungi using existing crimson/warped resources where appropriate; a limited decayed material only if justified. Do not add variants for every plant or log. Build chambers with ordinary walls and Black Salt Censers, no dedicated containment machines. Regular agriculture remains simple, optional optimizations through hydration/light/ash and regional plants. No seasons, nutrition, soil stats or rotation requirement.

## 8. Geography, navigation and the physical world

Continents separated by large oceans; cold north, temperate center, warm/hot south within each continent, gradual climate transitions, humidity and local variation. No guarantee every biome appears on each continent. Ensure essential structures (notably Abbey and Stronghold) available per continent where geographically feasible; optional major structures may be absent. Avoid impossible starting resource distribution. Preserve existing terrain/climate architecture rather than replacing it blindly. Structure placement should be regionally learnable; northern mainland Strongholds, temperate lowland villages, remote forest manors/Chateaus, upland Abbeys and Watchtowers, coastal/maritime ruins are candidate patterns subject to actual generation constraints.

Remove exact coordinates from ordinary survival/F3; retain useful performance diagnostics and authorized developer/admin access. Ordinary compass points north; Lodestone Compass tracks destinations. Depthmeter is an analog item displaying approximate depth bands, not exact Y. Maps, clocks, roads and landmarks remain meaningful. Horses, boats, pack animals, minecarts and Glider retain distinct travel roles; conventional firework-powered Elytra flight is retained.

Dynamic lighting is visual plus selected creature responses to held light; no need to force moving light blocks into the lighting engine. Ghouls react to brightness; zombie deterrence is substantial fire, not every held torch. Preserve atmosphere/performance and existing renderer work. Conventional lava-water reactions, horizontal slabs only, layers primarily snow. No ambient heat, fluid explosions or quicksand in current scope (quicksand may be revisited). Increase deep lava selectively.

Tropical Slime Block is a non-flowing permeable gel that creatures can enter, with suspension, cushioning and movement resistance. Prototype breathing, fall-damage behavior, item suspension and piston compatibility independently; no automatic inheritance of water hydration, currents, bounce or adhesion. Shared physical-media implementation where useful. No dedicated fluid machinery.

## 9. Building and visual palette

Retain useful shapes (stairs/slabs/walls, wooden fences/trapdoors etc.); selectively remove redundant surface variants. No automatic complete block families. Distinct tree species may share timber where visually appropriate; geography and silhouettes matter independently of plank color. Preserve existing palm, cypress, fir and other appropriate families; no stripped logs. Concrete is removed in favor of wool/terracotta; evaluate glazed terracotta and redundant stone variants rather than automatically deleting them. Marble and quartz should have distinct appearances (natural pale masonry versus refined otherworldly material).

Thatch from dry grass/straw, snowloggable flowers/plants, algae (surface growth candidate) and appropriate regional flora are intended additions/reconciliations. No layered ash/dry grass requirement. Preserve useful existing grapes, prickly pears, coconuts, peat, marble and other implemented content. Ordinary architecture matters: masonry resists zombies, entrances and light affect safety, walls contain Censers, accessible farmland supports golems, roads aid travel. No structural integrity/settlement room checklist. Petrified animals/plants offer a creative medium without dedicated statue families.

## 10. Inhabitants and combat behavior

Make the world inhabited rather than merely populated. Use limited recognizable behaviors, regional habitats and interactions instead of full ecological simulation. Existing mobs and assets should be inventoried before adding duplicates. A mob may justify itself by atmosphere alone; consolidate hides/bones and other resources while retaining distinctive foods when worthwhile.

| Creature | Direction |
|---|---|
| Zombie | Persistence, fire avoidance overcome in groups, gather/pressure entrances; 10% armor piercing target (ignore 10% of armor mitigation is proposed semantics); wooden doors, potentially gates/thatch breakable; ordinary walls secure |
| Skeleton | Positioning, distance and firing angles (prototype) |
| Spider | Ambush and climbing behavior (prototype) |
| Creeper | Surprise and existing destructive potential; preserve existing exceptions such as catfish avoidance if present |
| Enderman | Strange, recognizable existing behavior; no generalized End displacement system |
| Ghoul | Fast subterranean predator, avoids strong light; deep caves/Ossuary/mineshafts |
| Wraith | Spectral hostile in ancient structures; ordinary weapons less effective, silver effective, Silver Censer repels, Siphoning candidate |
| Piglin Ghost | Nether spectral counterpart using shared rules (deferred implementation) |
| Iron Golem | Village defense, observation/shadowing/intervention; 40% damage resistance and stone-tier-and-below tool immunity target, define damage semantics and counterplay |
| Clay Golem | Domestic cultivation and assistance (§7.3) |
| Amethyst Golem | Naturally occurring territorial guardian in Hollows; reacts to mining/disturbance, not player-constructible |
| Copper / Tuff / Snow Golem | Existing object interaction, display/atmosphere and lightweight defense; reconcile roles |
| Lich | Optional major Chateau encounter, spectral/undead mechanics, reusable Leeching catalyst |
| Piglin Merchant | Simple bartering, regional goods/Black Salt; no bypass of Fortress progression |
| Piglin Cultist | Witch-like counterpart, brewing/Rot interactions candidate |
| Warped Toad | Regional wildlife, possible Rot resistance/indicator |
| Farlander | Neutral unusual End inhabitants, simple bartering and distinct behavior |
| Illager Hunter | Solitary hunter of passive wildlife, camps/cabins, regional illager presence |
| Wandering Trader / Hermit | Merge into redesigned solitary traveler/hermit role; limited goods and behavior, no separate overlapping NPC systems |
| Raven, Deer, Capuchin Monkey, Mantis Shrimp, Lobster | Regional wildlife; exact behavior/drop design open |
| Brown Bear | Already present in inspected snapshot; reconcile |
| Tropical Slime | Associated gel resource (§8); spawning/drop balance open |
| Crunger | Identity unresolved; do not invent role |

Spectral movement can traverse selected thin obstacles, not solid masonry; define precise collision/pathfinding to keep homes secure. Ancient Bell does not affect enemies in combat. Wraith/Piglin Ghost share spectral rules; no unique resource for every mob. Wolves can be recalled with Dogwhistle; no forced loading or teleporting. Preserve passive/neutral/hostile distinctions.

Prior additions to verify: Illusioner, Iceologer, Wildfire, Zombie Nautilus, Barnacle, Ocean Creeper, Alligator, Catfish, Lizard, Bass, Nautilus, Copper Golem, Crab, Tortoise, Vulture, Mauler, Moobloom, Tuff Golem, Rascal, Penguin, Glare. Preserve useful existing implementations. Drowned remain aquatic threat but not Trident source under exclusive temple route. Review Husk, Stray, Bogged and other redundant variants individually. Warden remains exceptional threat; charging through weak blocks is an earlier candidate, not blanket destruction authorization. Remove Phantoms; Lurker redundant with existing Herobrine concept and not planned; Spore-Walker deferred. Rare Herobrine sightings, if present, retain mystery rather than turning into quest/combat content.

## 11. Civilization and structures

### 11.1 Villages and illagers

**Confirmed supersession:** villages generate independently of player progress; no iron/bed milestone, world flag or player-specific generation gate. Rarer than vanilla, preferably starting areas away from major settlements. Custom village builds; rebalance loot, food, beds and trade rather than making them invisible until unlocked. Early encounters and clever theft are allowed. Shared local reputation governs limited initial trade, trust through legitimate trade/defense, witnessed theft of designated valuable property and hostility. No visible bar, quest or omniscient detection. Track generated property provenance and witness proximity/visibility; player-owned goods and ordinary emerald possession never count as theft. Exact thresholds/recovery open. Iron Golems observe unfamiliar players, shadow suspicious ones and intervene against threats.

Illager Manor is regional hub, target one per continent with deterministic placement and fallback policy; irregular outpost rings, camps, hunters and patrols. Separate villages and illager structures geographically. No displayed territory maps. Natural raids initiated by regional conditions in loaded areas independent of player; not required to physically simulate travel from manor. Rare, cooldown-controlled, warning bells/horns, villagers shelter and golems defend. No unattended unloaded destruction or mandatory defense; reputation reward modest. Remove or repurpose conventional Bad Omen raid trigger so two competing systems do not undermine each other; exact raid UI and recovery rules open.

### 11.2 Structure hierarchy

| Structure | Identity and principal discovery |
|---|---|
| Abbey | Austere fortified stone complex, tall signal tower, restored brazier/Ember, crypt portal remnants; dimensional landmark |
| Ossuary | Burial complex, quiet corridors, bones, Wraiths/Ghouls, tarnished gear, silver/Censer/Bell examples; absorbs Catacombs |
| Hollow | Rare procedural underground cavern, large pillars/roots/crystal formations, territorial Amethyst Golems, petrification; ruins inside rather than template-only dungeon |
| Chateau | Unnaturally preserved remote residence, private chambers, petrified garden, spectral inhabitants, Lich; major optional landmark |
| Grove | Quiet overgrown clearing, root clearing and renewable White Root |
| Sunken Temple | Maritime expedition; exceptional Trident |
| Watchtower | Elevated navigation landmark, maps/Glider clues (loot open) |
| Illager Manor / Citadel | Organized hostile occupation, specialized equipment/template candidates |
| Villages / outposts / camps | Regional civilization and conflict |
| Mineshaft | Quarry variant rather than separate major structure |
| Stronghold | Northern mainland ancient dimensional gateway, familiar portal |
| Nether Fortress | Blaze Cinder, essential progression |
| End sanctuary | Farlander encounters and outer-island exploration |
| Small remnants | Cairns, ruined bridges, road sections, shelters, retaining walls; atmosphere and practical navigation, not mandatory loot |

Ancient paths connect major ancient structures with broken/incomplete sections. Use seed-consistent regional network and ordinary blocks; do not generate roads that always end in loot. Shared architectural vocabulary: stone brick/cobble/moss, recessed arches, pillars, geometric motifs, raised braziers, clay vessels, iron bars, amethyst accents, narrow entrances opening into chambers. Distinct silhouettes (Abbey tower, Chateau steep roofs/chimneys, low Ossuary, slender Watchtower). No explicit real religious iconography or lore; connections remain suggestive. Some continents may lack optional landmarks; wilderness should predominate. Preserve and reconcile existing structures rather than restoring removed vanilla variants blindly.

### 11.3 Lich encounter

Major optional encounter in Chateau, comparable in significance to Wither. Integrates Siphoning, spectral movement, undead and silver/Censer interactions; exact attacks, difficulty and encounter trigger open. No Ancient Bell combat interaction; player can prepare using ordinary architecture and retreat. No mandatory Nether gear or specialized artifact checklist. Reward is reusable rare catalyst enabling Leeching, potentially further supernatural interactions if independently justified. Name/item appearance, recovery and additional uses open. Do not create complete boss equipment family.

### 11.4 Beacon

Retain selected vanilla buffs and add broad environmental effects; contrast with Censer's small specialized area. Protection and Preservation preferred initial environmental candidates, Growth and selected buffs subject to balancing. Active Beacon enables Netherite smithing nearby; Wither remains optional for other progression. Avoid absolute immunity or redundant Censer replacement. Exact effect set, range, activation and discovery feedback open.

## 12. Dimensions (implementation deferred until Overworld is coherent)

### 12.1 Nether

First portal ignition requires an Ember originating from Abbey or its renewable derivative. Previously activated intact frames can be reignited with ordinary fire; substantially dismantled/rebuilt frames require Ember. Persist frame activation safely, including reload, alternate dimensions and automatic return-portal generation. Define intact-frame identity and recovery for stranded players; no permanent softlock. Do not allow ordinary ignition of a new frame through alternate items/dispenser/explosion without intended authorization.

Retain recognizable Nether but emphasize red Rot, decay, fungal masses, bones and contrasting warped life. Local physical sources, Black Salt suppression and controlled cultivation connect back to Overworld (§7.5–7.6). No pervasive offline spread or global status meter. Piglin Merchant, Piglin Ghost, Piglin Cultist and Warped Toad are planned later inhabitants. Preserve Nether Fortress significance. Blazes drop **Blaze Cinder**, not Blaze Ember; relight directly in transformed Hearth to produce Blaze Powder. Distinguish Ash, Ember and Blaze Cinder visually and mechanically. Audit rods, powder, brewing fuel, Eyes of Ender and all alternate drops/trades. No extra special fuel or blast-furnace relighting.

### 12.2 End

Enter on an outer End island, travel inward via island chains and ancient gateways to central Dragon. Primarily atmospheric/geographical changes; no broad spatial anomaly or random teleportation system. Avoid thousands of blocks of mandatory void bridging or gateway-key checklist. Ensure viable initial arrival, return, respawn/death recovery and progression before Elytra. Preserve conventional powered Elytra flight. Dragon encounter initially recognizable (further redesign not committed).

Farlanders are rare unusual neutral inhabitants with simple bartering and distinct behavior, isolated sanctuaries rather than purple villagers/profession trees. Architecture may echo Overworld motifs without explaining their origins. **Ender Quartz** replaces lapis for higher enchanting (up to +2 level extension with per-enchantment caps). No new End equipment tier or mandatory additional spatial magic system. Exact ore acquisition, gateway behavior, return rules and trade contents open.

## 13. Discoverability, advancements and atmosphere

For each consequential unfamiliar interaction, design environmental observation, association and feedback together. Mandatory mechanics need multiple independent clues, reliable access and recoverability; optional discoveries may remain rare and obscure. Examples: intact Hearth in shelter; Abbey brazier near obsidian frame; clay figures and Bell in same ancient chamber; Wraith avoiding silver smoke; Rot stopping near Black Salt; petrifying animals beside amethyst; healthy Grove vegetation. Ordinary recipe book supports crafting, not supernatural instruction. Use particles, sounds, state changes and accessible visual cues; no explanatory lore/chat/action-bar. Do not rely solely on color or audio for essential feedback.

Branching advancement tree inspired by older achievements; most unfamiliar supernatural milestones hidden until discovered. Recognize achievements, not prescribe tasks or grant permission. Retain ordinary names and consider familiar achievements where appropriate. Existing advancement implementation must be reconciled. Preserve early atmosphere, dynamic light, fog, warm/cool contrast, subtle sounds/music; no constant heavy effects or cinematic boss overlays by default. Keep peaceful wilderness meaningful.

## 14. Explicit exclusions and scope boundaries

Do not implement Fallow Wood, Bound Stone, universal settled resources, ordinary-tool environmental scarring, mandatory consecration, ritual meters, exact sustenance maintenance, mandatory recipe unlocks, replacement XP, industrial plumbing/wiring/lubrication, mechanical Hearth aging bonuses, Claymore, Snow Shovel, ambient heat mechanic, vertical slabs, layered ash/dry grass families, lava-water explosions, petrified wood families, global Rot spread, generalized End displacement, held Censer aura, Ancient Bell combat, progression-gated villages, Mending or Phantoms. Remove Smoker; Fletching Table conditional on no distinctive use. Quicksand deferred/removed from current scope; Tallow, Sulphur, Silt Flats, Lurker, Spore-Walker and other earlier candidates not committed. No automatic new wood or animal resource families. Do not delete save-sensitive registries without migration policy.

## 15. Outstanding design and balancing decisions

These are not invitations to silently choose final mechanics. Resolve at the relevant milestone, with small prototypes and survival tests.

| Area | Remaining details |
|---|---|
| Opening | Stone recipes, reliable flint loot semantics, Hearth exact ring/UI/fuel/ash/brick recipe, straw bed partial sleep, cloth recipe, food queues/values |
| Equipment | Alloy ratio, ore distribution, mining tiers, material stats, silver target tags, template/Trident/Mace sources and renewability, shield fraction, Glider behavior |
| Enchanting | Complete catalyst map, book compatibility, level selection, bookshelf/cost/cap rules, exact retained generic effects, migration, repair costs |
| Influence | Obstruction and range, smoke feedback, config persistence, redstone, Censer boss resistance |
| Transformations | Clay Figure recipe, golem storage/tasks, petrifying formation acquisition/rates/identity, Rot spread/recovery, White Root growth/remedy |
| Civilization | Reputation thresholds/witness rules, trade availability, raid timing/UI/recovery, manor fallback, road generation |
| Dimensions | Abbey restoration/Ember renewability, portal-frame persistence/recovery, Blaze Cinder conversion, gateway/arrival/return rules, Farlander trade |
| Presentation | Debug permissions, hidden advancements, exact names/assets and accessibility feedback |

Illustrative playthrough pacing discussed previously (e.g. first Hearth/iron within several active hours, End after tens of hours) is not a measured target or enforced duration. Record actual experience before tuning. The anti-magic extension to Black Salt is explicitly parked in §7.5.

## 16. Snapshot reconciliation (source evidence, not runtime certification)

Historical static findings from the previously supplied `minecraft-redux-indev.zip`; not a fresh audit of the current working tree. The following selected files were inspected in the earlier revision:

| Source path (relative to `src/main/`) | Finding |
|---|---|
| `java/com/haugen/redux/content/food/MealHealing.java` | Each meal tracks independent healing; default 12-tick interval. Audit stacking and persistence rather than reimplementing. |
| `java/com/haugen/redux/block/StrawBedBlock.java` | Custom straw bed class exists; reconcile sleep/respawn/destruction behavior. |
| `resources/data/minecraft/loot_table/entities/sheep.json` | Authored sheep loot has rabbit hide and mutton rather than wool; inspect actual loading and loot function syntax. |
| `generated/data/minecraft/recipe/shears.json` | Steel ingots required; change authored recipe source only if approved. |
| `java/com/haugen/redux/item/SwordItem.java` | Custom class extends generic Item, so verify Silver Sword combat behavior rather than assuming complete sword implementation. |
| `java/com/haugen/redux/entity/BrownBear.java` | Brown Bear entity class exists, along with client renderer/assets. |

Previous static audit also reported continental terrain and regional structures, custom villages/structures, branching advancements, existing steel tools and atmospheric rendering. Recheck those findings and their source paths in Phase 0; do not duplicate them. A filename search did not identify dedicated classes/assets for most newly listed concepts; this is not conclusive evidence of absence. No build, datagen or runtime playtest was performed for this revision.
