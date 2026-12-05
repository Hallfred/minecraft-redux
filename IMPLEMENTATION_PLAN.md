# Minecraft: Growth of the Soil — Implementation plan

Companion to `GAME_DESIGN.md` · Consolidated 3 December 2026

For Codex in the local IntelliJ working tree. Target Minecraft 1.21.1 / Fabric, subject to repository verification. This is an ordered implementation roadmap, not a statement that the features are already implemented. The design document governs gameplay intent; this plan governs scope, dependencies, acceptance and reporting. Confirmed decisions supersede older prototypes. Do not implement the deferred Black Salt anti-magic extension or other parked proposals by default.

## 1. Agent operating rules

1. Read the full game design, repository instructions, branch/status and build configuration. Preserve user changes; do not reset or overwrite unrelated files. Verify mappings, Loom, Java, Gradle and actual task names rather than assuming them.
2. Reconcile existing code, assets, generated data and prior implementations before editing. Prefer extending established conventions, registries, tags, mixins and datagen; do not duplicate systems or refactor unrelated code.
3. Deliver one bounded, playable milestone (or sub-batch) at a time. State current behavior, exact affected paths, dependencies and open design questions before edits. Implement confirmed behavior; keep numerical prototypes explicit and isolated. Stop the affected subtask if an unresolved design decision is consequential; continue independent work where safe.
4. Gameplay is server-authoritative; client rendering is presentation. Persist state save-safely. Avoid forced chunk loading, world-wide scans, unbounded tick work and automatic regeneration of existing terrain. Validate multiplayer and dedicated-server behavior even though the design playthrough is singleplayer.
5. Keep presentation native to Minecraft. No player-facing Redux/mod branding, lore explanations, action-bar tutorials, new progress bars or quest prompts. Do not rename technical registry IDs solely for branding. Preserve accessibility and ordinary interface feedback.
6. For removal/replacement, audit recipes, tags, loot, trades, advancements, worldgen, entities, translations, professions and existing saves. Plan migration or document why a fresh-world requirement is unavoidable; do not silently corrupt or delete existing content. No advancement-gated crafting or player/world-progress village generation.
7. Use actual repository build/datagen/test tasks. Report commands, results, known failures and tests not run. Do not claim playtests unless performed. Record decisions and deviations with status and relevant design section.
8. Keep broad Nether/End implementation deferred until Overworld foundations and integration are coherent. Design contracts and compatibility stubs are allowed if necessary; do not ship dead-end progression or unapproved broad rewrites.

## 2. Milestone map

| Phase | Playable outcome | Depends on | Design sections |
|---|---|---|---|
| 0 | Audited baseline and safe first batch | — | §0, §16 |
| 1 | First week: survival, Hearth, metallurgy, bed | 0 | §2, §3.1 |
| 2 | Regional Overworld: navigation, civilization and structures | 1 | §8–11, §13 |
| 3 | Equipment, mining, enchanting, repair and brewing contract | 1–2 | §4–6 |
| 4 | Ancient world: Ossuary, Bell, Censer, Clay Golem | 1–3 | §7.1–3, §10–11 |
| 5 | Environmental transformation: Hollow, petrification, Grove | 4 | §7.4–6, §8–10 |
| 6 | Abbey and extraordinary fire | 1–5 | §3.2, §11–12 |
| 7 | Nether and Rot | 6 | §7.5–6, §12.1 |
| 8 | Advanced Overworld: Lich, Beacon, Netherite | 3–7 | §4, §6, §11.3–4 |
| 9 | Outer End, Farlanders, Ender Quartz, Dragon journey | 3, 6–8 | §6, §12.2 |
| 10 | Complete integration and refinement | All | All |

Phases are delivery order, not player progression gates. Independent small batches can be reordered if they do not break dependencies. In particular, early deep mining, ordinary enchanting, Censer ingredients, creature AI and structure art may proceed before later phases. Black Salt, Leeching, Ender Quartz and Netherite interfaces need explicit integration contracts earlier than their final acquisition routes. A release candidate must remain playable end-to-end: until Abbey + Blaze Cinder path is complete, do not remove the only working legacy Nether/End route from normal survival. Use isolated development tests or atomic transition, not permanent unintended bypasses. Do not expose incomplete recipes as final gameplay.

## Phase 0 — Baseline and reconciliation

**Goal:** determine exactly what already exists and identify conflicts with the final design before touching gameplay.

Inventory source/main/client, resources and generated data for:

- Worldgen: continents, temperature/humidity, terrain, rivers, biomes, structures, spawn selection, removed vanilla content, regional placement and any custom asynchronous searches.
- Survival: flint/stone recipes, sheep loot, shears/steel, straw beds, hunger/exhaustion/food healing, sprint and campfire fear/group thresholds.
- Entities: registered mobs, assets, AI, spawning, loot, Copper/Tuff Golems, Brown Bear, Herobrine and existing creature relationships; check candidate mobs without assuming absence.
- Equipment: spear backport, Silver Sword, mattock, compound bow, materials, tools, armor, shield, XP, enchanting, anvils, brewing and repair.
- Civilization: villages, loot/trades, illager structures, raids, reputation and advancements.
- Presentation: F3/coordinates, recipe book, fog/light/renderer/Sodium, HUD, names, sounds and translations.
- Build/datagen/test infrastructure, registries, save-sensitive identifiers and migration risks.

Historical evidence from earlier ZIP inspection is in GAME_DESIGN §16: independent meal-healing schedules in `MealHealing.java`, `StrawBedBlock.java`, sheep loot without wool, steel shears recipe, custom `SwordItem.java` extending generic Item, and existing Brown Bear class/assets. Reopen exact current files; no fresh source/runtime certification is implied. Earlier reported continental generation, atmospheric rendering, regional structures and advancements may already satisfy substantial parts of this roadmap.

**Deliverable:** reconciliation matrix with feature, confirmed design reference, implemented/partial/missing/conflict/deferred status, exact current file paths, observed behavior, dependencies, save risks, proposed action and verification. Record baseline Gradle/datagen/test commands and failures. Identify what is safe to tackle in Phase 1A. Do not change gameplay during audit.

**Exit:** reproducible baseline or documented pre-existing failures; first batch scoped to actual code.

## Phase 1 — The first week

### 1A. Primitive tools, fire and opening night

Implement flint prerequisite for stone tools and reliable flint drops from shovel-broken gravel; resolve exact recipe layout, Silk Touch/Fortune and gravel conservation. Keep wooden tools and pre-iron fire accessible. Audit starting biomes for gravel, clay, wood, food and stone. Reconcile campfire avoidance/group thresholds (earlier prototype ≤3 flee, ≥4 advance), preserving counterplay and ordinary shelter. Do not make torches equivalent to campfires. Add bounded zombie behavior changes only where already sufficiently scoped.

**Acceptance:** stone tools require intended ingredients with no advancement gate; shovel gives reliable flint; no grinding loop or iron/fire circular dependency; valid survival start across sampled regions; campfire deterrence responds to groups and relighting without long unexplained startup delays; stone walls remain secure.

### 1B. Food and health

Refine existing healing rather than duplicate it. Single active finite food-healing process; additional meals queue/extend without multiplying rate. Establish recovery amount/duration table and queue limits, full-health eating, death/reconnect, special food, peaceful and potion policies. Remove hunger HUD, starvation, exhaustion sprint limits and vanilla hunger-driven healing. Audit all food/exhaustion-dependent systems, including effects and respawn. Keep compact food catalogue and meaningful regional varieties.

**Acceptance:** repeated eating cannot multiply recovery rate; healing respects max health, persists only as intended and handles damage/Siphoning; sprint independent of hunger; no hidden hunger restrictions; no client/server divergence. Test interrupted eating, healing while damaged, multiple foods, death, reconnect, peaceful and multiplayer.

### 1C. Hearth and metallurgy

Prototype specific small stone circle with simple inventory, accepted stone tags/rotations and ordinary pre-iron ignition. Use bounded pattern validation on changes/interaction; prevent repeated broad scans. Fire clay into bricks; require fired bricks for furnace. Produce renewable ash; retain ordinary campfire, cooking and general furnace functions. Remove Smoker with safe replacement/migration; avoid adding extra processors. Steel iron/blast-furnace route and blast furnace recipe must not depend on Steel itself. Hearth stronger fire deterrence, not absolute. Cosmetic aging separately persisted and never influences function. Add intact environmental examples in existing/new small shelters.

**Acceptance:** fresh player can build/ignite Hearth using primitive materials, fire clay, craft furnace and process iron; ash renewable without free infinite input loop; invalid ring/fire changes update functionality; rotation and nearby building additions work; inventory transaction, hoppers where compatible, unload/reload and concurrent use safe; cosmetic age has no mechanical effect. Test multiple Hearths and chunk borders. Verify no bypass from loot/recipes trivializes first metallurgy.

### 1D. Beds, agriculture and textiles

Verify sheep no wool on death, preserve shearing/regrowth/breeding/meat and current steel shears. Agree renewable cloth recipe (wool candidate), two-cloth permanent bed ingredients and rare zombie cloth drop. Straw bed disposable, no respawn, partial night advance; prevent cheap repeated skipping from defeating intended night experience. Remove Phantom and replace membrane-related recipes/repair (cloth or existing resource). Thatch from straw/dry grass; modest optional ash soil benefit. Audit wool/string/beds/trades/structure loot. Preserve legitimate alternate routes.

**Acceptance:** both bed types behave correctly in singleplayer and multiplayer; no insomnia punishment; cloth renewable with viable shears route, alternate rare drops balanced; farmland useful without new statistics; permanent bed still valuable; repair routes remain feasible. Play first-week shelter-first and exploratory routes on several seeds, recording times, deaths, confusion and enjoyment rather than enforcing timing targets.

## Phase 2 — The wider Overworld

### 2A. Geography, navigation and palette

Reconcile current continent/climate functions and regional generation. Sample multiple seeds and map distributions: north cold, center temperate, south warm, gradual transitions, ocean separation and starting resources. Preserve local terrain variation and existing region-specific content. Establish deterministic essential landmark availability per continent where feasible, optional omissions and fallback rules for unsuitable terrain. Do not regenerate chunks. Ordinary compass points north; lodestone tracks destinations. Analog Depthmeter shows broad bands; remove exact survival coordinates including F3 while preserving authorized diagnostics. Keep conventional powered Elytra flight, boats, mounts and minecarts. Audit palette and wood families; useful shapes retained, horizontal slabs only, no stripped logs, no concrete reintroduction. Consolidate redundant variants with migration; snowloggable plants/algae where worthwhile.

**Acceptance:** seed maps demonstrate intended climate/structure patterns and viable starts; compass/Depthmeter respond correctly in applicable dimensions; diagnostic access preserved; no accidental coordinates HUD or registry breakage; no forced chunk loads or worldgen regression. Document exceptions to per-continent essential placement.

### 2B. Civilizations and raids

**No village generation gate.** Remove/avoid player or world-progress conditions. Rarer independent villages, custom builds, spawn distance, curated loot and limited initial trades. Reputation based on legitimate trade, defense and witnessed theft of designated property. Track provenance and witness conditions; protect player-owned items. Golem observation/shadowing/intervention, 40% resistance and immunity to stone-and-below tools only after damage semantics agreed (projectiles, unarmed, indirect, magic, environmental). Regional manor target one per continent, deterministic fallback, irregular outpost rings and village separation. Natural raids from regional loaded-area conditions, not player Bad Omen or actual unloaded march; rare cooldowns, bells/horns, NPC shelter/defense, no offline destruction. Remove/repurpose competing trigger. Merge Hermit with redesigned Wandering Trader; Hunter camps and behavior; no duplicate trade systems.

**Acceptance:** same seed independent of player advancement, generation order/restart stable; no missing villages due to early exploration; theft triggers only under agreed witnessed/property conditions; trade trust recoverable; golems behave observably without HUD; raids rare, loaded-only, recoverable and not repeatedly forced on player; no major early loot skips. Test multiple players with different reputation and village unload/reload.

### 2C. Structure network and discovery

Inventory existing builds and generation conventions before new templates. Build seed-consistent old paths connecting major ancient landmarks with incomplete sections, bridges, cairns, shelters and retaining walls. Use shared ordinary block motifs and distinct silhouettes. Plan structure roles from §11.2, not a loot-chest checklist; consolidate Catacombs into Ossuary and Quarry into mineshafts. Build and test each landmark as its gameplay becomes available (Phases 4–9). Preserve wilderness and regional variation; do not guarantee all optional structures on every continent. Keep existing removed structures from silently returning.

**Acceptance:** route fragments point toward actual landmarks often enough to teach navigation; terrain placement/foundations/clearance work; no pervasive roads or excessive loot density; seed consistency and bounds/performance verified; every required unfamiliar mechanic has environmental examples in the relevant structure batch.

## Phase 3 — Equipment, mining, enchanting and repair

### 3A. Materials and tools

Audit existing steel, silver placeholder, spear, Mattock and Compound Bow. Build relative stats/harvest-level/rarity/enchantability/maintenance table before production. Copper+gold Black Bronze alloy; first durable broadly enchantable tier. Diamond rare deep enchantable pinnacle; Titanium highest raw stats/durability, non-enchantable; Netherite non-enchantable with later restoration. Gold enchantable; iron not broadly enchantable; resolve silver/steel and exceptions. No full steel/silver families. Silver specialization target spectral creatures, ordinary weapons still viable. Increase deep lava/terrain hazards, remove diamonds from chest loot; no ambient heat/fluid explosions. Validate mining-level loops and feasible obsidian/Ender Pearl acquisition.

Implement/adjust spear, ordinary sword (retain sweeping; no Claymore), Mattock versatility, Scythe small-area mature harvest without replant, precision Compound Bow; remove Snow Shovel or merge its role. Ordinary Shield partial mitigation, Padded Shield fully blocks normally blockable directional hits with cloth/reinforcement/rare physical template. Define template placement and renewability, Mace source without Trial Chambers, exclusive Sunken Temple Trident route (no drowned drops once viable), Glider and Dogwhistle. Preserve ordinary crafting except exceptional upgrades. Audit all alternative sources and migration before removing old ones.

**Acceptance:** representative tools have distinct roles, no required complete tier ladder, no unintended repair/harvest loops, silver strong against intended enemies but not universal, shields respect direction and attack exceptions, Scythe only mature crops and no replant, Compound Bow precision visible in tests, Dogwhistle recalls owned nearby wolves without teleportation. Compare ore distributions and acquisition routes; test durability, crafting, loot and gear balance. Defer final Netherite upgrade gate until Beacon/Hearth route works.

### 3B. XP, enchanting, anvil and grindstone

Coordinated change: remove XP bar/orbs/rewards/requirements, replace enchant/anvil mechanics before release. Audit all vanilla/custom consumers including commands, brewing/trading/breeding/fishing/smelting. Deterministic equipment/book + Lapis or Ender Quartz + catalyst, bookshelf limits, preview and transaction. Define complete catalyst map, compatibility, level selection, cost, extended per-enchantment caps (up to normal +2), reusable Lich catalyst contract and optional enchanted books. No dedicated essences. Remove most generic stat boosts, preserve functional capabilities; explicit per-enchantment migration/loot policy. Mending removed. Anvil indefinite material repair + iron service cost, no escalating penalty; grindstone disenchant/surface treatment, not duplicate full restoration. Elytra ordinary repair route. Tarnishing as item property, restorable via anvil; preserve enchantments/identity appropriately.

**Acceptance:** identical valid input/setup yields identical result; invalid combinations cost nothing; bookshelf and material restrictions consistent across table/books/anvil/loot; no repeat application beyond caps; XP removed without broken reward systems; no Mending loophole; repair indefinitely viable; no shift-click/cancel/concurrent transaction duplication; migration explicit. Test Ender Quartz and Lich catalyst contracts with controlled development fixtures until acquisition exists.

### 3C. Brewing and combat-effect contract

Keep brewing architecture, preserve viable Blaze Powder route until Phase 7 atomic transition. Curate effects rather than add arbitrary potion catalogue. Define Siphoning temporary max-health effect, stacking/duration/minimum, milk and recovery; White Root remedy contract and Leeching eligible hostile kill healing. No hit-based Leeching; no passive/construct farming exploit. Balance food, ordinary regeneration, Instant Health and future effects together.

**Acceptance:** health cap and HUD reflect effect; expiry and death/reconnect safe; no permanent max-health loss; food/potions respect cap; Leeching attribution and exclusions tested; no production availability of future boss/Nether ingredients before their intended route. Complete acquisition tests in Phases 5, 7 and 8.

## Phase 4 — The ancient world

### 4A. Ossuary, spectral creatures and Censer

Build Ossuary with quiet rooms/corridors, Wraith/Ghoul encounters and curated tarnished/silver loot. Implement shared spectral damage tags and Censer response for later Piglin Ghost/Lich. Ghoul fast underground predator avoids strong light; Wraith selected thin obstacles but not masonry. Ordinary weapons remain possible; Silver Sword and Censer meaningful. Integrate dynamic held light visuals and selected brightness responses without expensive moving light-block updates. Preserve existing rendering/Sodium conventions.

Censer is a portable item and placeable metal vessel, only active when placed/lit; configure with Ash, Silver or later Black Salt by right-click, persistent single influence, no recurrent fuel. Define configuration storage/extinguishing/relocation, smoke appearance, radius and solid-wall/open-passage obstruction; limited redstone switching. Identical effects nonstacking. Prototype partial boss resistance. No held aura or Amethyst/Lich effects by default. Reuse shared influence infrastructure only as actual second/third sources require it.

**Acceptance:** light and fire reactions are distinct; spectral cannot cross solid home walls; Censer configured in world, persists/reloads, stops when extinguished/disabled, walls block and openings pass influence; no stacking or infinite item duplication; Ash/Silver practical but not invulnerability; Black Salt contract tested with fixtures only until Nether acquisition. Environmental examples teach silver and smoke.

### 4B. Ancient Bell and Clay Golem

Handheld Ancient Bell, right-click rings; environmental vibration events, amethyst/sculk integration, no combat effects or universal keys. Bound propagation and cooldown; no recursive loops. Clay Figure alone plus Bell animates, no Censer. Associate with nearest Hearth; fallback near awakening. Persistent entity/figure identity and future Black Salt dormancy contract. Domestic harvest, replant, collect produce, accessible storage and simple fire-tending as scoped. Slow local tasks, carrying limits, no chunk loading/mining/crafting/breeding or industrial scheduler. Differentiate from Copper/Tuff Golems. Provide rare ancient examples with figures and Bell.

**Acceptance:** animation works with only required objects; identity/health/inventory state handled without duplication across dormancy/reanimation and reload; no combat stun or other enemy effect; normal sculk/redstone response without infinite loop; golem harvests/replants eligible crops, avoids griefing player builds and respects home/task boundaries. Test multiple golems, inaccessible crops, full containers, dormant transport and Hearth destruction/relocation. Complete legitimate Black Salt dormancy acquisition in Phase 7.

## Phase 5 — Environmental transformation

### 5A. Hollow and petrification

Rare procedural cavern integrated with terrain, not a single giant template. Large formations, amethyst, ruins and naturally occurring territorial Amethyst Golems; behavior responds to disturbance/mining, not craftable. Rare supernatural amethyst formation is petrification source. Gradual visible transformation for ordinary animals/selected small plants; inert state preserves identity/pose and relevant data. Define source acquisition and controlled reproduction. Direct Black Salt restores; Censer stops ongoing process without reversing completed statues. No petrified wood family or hostile/boss combat exploit. Prototype breaking/relocation and physical collision safely. Use bounded transformation updates.

**Acceptance:** Hollow generation and guardian behavior distinctive; ordinary animals/plants transform visibly and persist; direct reversal restores identity safely with no duplicate entity/item; completed sculptures remain stable near Censer; no unintended player/boss permanent immobilization; source can be controlled without unbounded spread. Test entity unload/death, breeding/taming metadata, chunk boundaries and invalid targets. Include environmental teaching samples.

### 5B. Grove and cultivation

Generate rare overgrown Grove with clearable roots, visible recoverable change and renewable White Root. Define ordinary growth conditions and harvest; no meter, exact timer ritual or mandatory tier. Implement restorative environmental behavior and brewing remedy for Siphoning. Rot recovery integration contract for Phase 7. Ordinary farming remains independent. Review wildlife, shared hides/resources and regional crops without excessive unique drops.

**Acceptance:** Grove interaction discoverable without prose, renewable at home and not mandatory; failure recoverable; remedy works as agreed without ordinary food/healing exploit; no global scanning or artificial settlement gate; no unnecessary recipe families.

### 5C. Physical primitives and atmosphere

Prototype Tropical Slime Block as non-flowing permeable gel: suspension, cushioning, movement resistance. Test entity and item physics, breathing, fall damage, collision, piston behavior (provisional), water interaction and multiplayer synchronization; do not copy all slime/water properties. Preserve conventional fluid mixing and horizontal slabs; no quicksand, layered ash or ambient heat. Continue dynamic light, snowloggable plants and palette refinements with measurable performance checks.

**Acceptance:** gel has a distinct useful physical behavior, no duplication/trapping/crash or fluid cascade, ordinary blocks unchanged; visual lighting and selected mob behavior correspond sufficiently; existing renderer performance remains acceptable.

## Phase 6 — The Abbey and extraordinary fire

**Gate:** Overworld milestones coherent; review before broad dimension changes. Abbey must be reliably available per continent where feasible, visually recognizable and connected to ancient path network. Restore brazier and ignite normally; no Bell/Nether prerequisite. Renewable Embers, valid Hearth transformation, ordinary functions retained and additional recipes contract. Portal ignition: new valid frame requires Ember; previously activated intact frame ordinary fire relight; rebuilt frame requires Ember. Design persistent frame identity, auto-generated return frames, dispenser/alternate ignition audit and stranded-player recovery. Do not switch off legacy routes until Phase 7 production chain ready.

**Acceptance:** Abbey can be found and restored without Nether items; ordinary fire yields renewable Embers; loss recoverable; Hearth transformation persists, no cosmetic age dependency; first portal Ember gate correct; intact relight after extinguish/restart correct; dismantled frame not an unintended bypass; automatic return portal marked appropriately, no entrapment. Test all dimensions, frame shapes/corners, explosions and alternate ignition paths. Mandatory environmental clues tested with unfamiliar player.

## Phase 7 — Beyond the fire: Nether and Rot

Implement only after Overworld gate. Preserve recognizable Nether terrain while emphasizing red Rot and contrast with warped life. Physical bounded sources, susceptible targets, visible changes, reversible recovery. Stone/ordinary durable builds unaffected; no offline spread/forced chunks/global meter. Black Salt Nether acquisition practical, directly reverses selected petrification and Clay Golem animation; Censer suppresses ongoing transformation but does not undo completed statues. White Root supports recovery. Control a few useful Rot cultivation outputs; use existing fungi/resources where possible. Define harmful personal exposure only if justified, without additional bar. Add Piglin Merchant/Ghost/Cultist/Warped Toad in scoped batches; shared spectral rules, simple bartering, no bypass of Fortress.

Replace Blaze Rod/Powder acquisition with **Blaze Cinder → transformed Hearth → Blaze Powder**; no separate Ember charge or blast-furnace route. Audit every Blaze rod/powder drop/recipe, brewing stand/fuel, Eyes of Ender, trades and loot, retain viable dependencies. Activate new portal and blaze progression together as production-ready transition. Distinguish Ash, Ember, Blaze Cinder. Do not implement expanded enchantment-nullifying Black Salt (§7.5 design): parked experiment only.

**Acceptance:** fresh survival route Abbey→portal→Fortress→Cinder→home Hearth→Powder→brewing/Eyes works without circular dependency; alternate sources cannot trivially bypass intended gate; no stranded player on portal extinguish; Rot bounded, reversible and reload-safe; protected construction stable; direct Black Salt reversal and Censer suppression different; cultivation yields worthwhile limited outputs without spreading beyond containment; multiplayer griefing/performance tests. Test lost Ember, lost Hearth, destroyed portal, repeated relights and return.

## Phase 8 — Advanced Overworld: Chateau, Lich, Beacon, Netherite

Finalize deep mining and material balance in context of complete early systems. Build Chateau with spectral encounters and environmental clues; optional Lich integrates established Siphoning, undead, silver and Censer mechanics. No Ancient Bell combat, mandatory ritual or specialized gear checklist. Reusable rare catalyst for Leeching, medium consumable; define acquisition, loss/recovery and optional other interactions only if justified. Boss counterplay via ordinary construction/retreat, not total Censer immunity. Beacon retains selected buffs and adds broad environmental effects (Protection/Preservation preferred candidates; exact set open). Smithing Table in range of active Beacon required for Netherite upgrade, independent Diamond/Titanium route. Transformed Hearth restores Netherite without extra ingots or XP, no passive repair.

**Acceptance:** optional Lich feasible with several equipment strategies; reusable catalyst not consumed by enchanting and no forced boss farming; eligible hostile kill Leeching balanced; no mandatory Lich/Wither for End path. Beacon influence and active-range smithing validated server-side; inactive/out-of-range fails without consuming materials; Netherite repairs safely through Hearth, no enchantment bypass. Compare raw Titanium, enchanted Diamond and Netherite across mining/combat/maintenance. Test failed transactions, catalyst loss/recovery, Siphoning expiry, boss reload and Beacon destruction.

## Phase 9 — The End

Outer-island entry; island chains and ancient gateways provide meaningful inward travel to central Dragon without mandatory thousands-of-block bridging or key checklist. Define safe arrival, return, respawn/death/re-entry, gateway destinations and Dragon prerequisites before worldgen edits. Atmospheric/geographical emphasis; no generalized spatial anomalies. Farlanders neutral unusual inhabitants with simple bartering/sanctuaries, no full villager professions. Ender Quartz acquisition integrated with existing deterministic enchanting +2 contract. Preserve conventional powered Elytra and viable repair. Dragon initially recognizable; further redesign outside current scope.

**Acceptance:** player can enter, travel inward without Elytra, reach/fight Dragon, return and recover after death; gateway routes cannot strand player or trivially skip intended journey; Farlander behavior/trades distinct and balanced; Ender Quartz works only within approved per-enchantment caps and material compatibility. Test seeds, arrival terrain, save/reload, multiplayer, portal/respawn states and progression after Dragon.

## Phase 10 — Integration, presentation and release readiness

Reconcile every confirmed feature with actual code and design. Branching advancements record achievements; hide most unfamiliar supernatural milestones until discovered; no crafting/generation locks. Reduced conventional recipe book, no supernatural instructions; all valid recipes work before discovery. Audit UI/textures/sounds/particles/lighting/branding and accessibility. Verify removed content stays removed, conditional Fletching Table resolved with profession migration, Grindstone retained, ordinary fluids/slabs/Elytra unchanged. Review loot/trades/recipes, all removed XP dependencies, no dangling placeholder entries, all intended biome/structure integrations and save policy.

Run fresh-world survival playtests across diverse seeds and play styles; perform compatibility/upgrade tests separately. Record observed time to first fire, stone, Hearth, iron, bed, Black Bronze, Abbey, Nether, Cinder/Powder, Stronghold, End, and optional discoveries. Compare actual frustrations, confusion and choices rather than enforce illustrative hours. Include unfamiliar veteran players where feasible; no external instructions for essential discoveries during the first test. Evaluate long-term building, agriculture, domestic golems, controlled Rot, petrification, regional travel, village defense and repair.

**Exit:** each required dependency viable, no common trivial skips or permanent softlocks, optional branches genuinely optional, no unresolved critical migration/performance/transaction issues. Report outstanding balance changes and deferred features explicitly.

## 3. Cross-phase implementation contracts

Extract shared infrastructure after at least one concrete use, not an overengineered universal framework.

| Contract | Consumers and safeguards |
|---|---|
| Environmental influence | Campfire/Hearth deterrence, Censers, Rot, petrification, Beacon; bounded queries, distinct target tags, obstruction for Censers, nonstacking, no forced loads |
| Reversible transformation | Clay Figure/Golem and petrified organisms; persistent identity, atomic transitions, no duplicate entities/items, explicit direct reversal vs suppression |
| Resonance | Bell, amethyst, sculk; existing vibration events, bounded relay, no combat effects or recursive loops |
| Material/equipment properties | Tarnish, spectral damage, enchantability, repairs, item data migration, stable IDs |
| Processing | Hearth inventory, alloys, Ember, Cinder, Netherite; atomic resource transactions, valid state checks, no circular recipes |
| Regional placement | Continents, landmarks, roads, villages, manor/outposts; deterministic placement/fallback, chunk-order independence, no retroactive overwrite |
| Reputation | Witnessed theft, trade, defense, golem responses; per-player/local attribution, no omniscient theft or visible meter |
| Creature AI | Fire/light avoidance, spectral movement, group behavior, domestic tasks and territorial defense; bounded pathfinding/tick budgets |
| Physical media | Tropical Slime collision/suspension/cushioning; no changes to ordinary fluid behavior |
| Health/effects | Single food healing process, Siphoning max health, White Root remedy, Leeching kill attribution; server authoritative, no stacking exploits |

## 4. Decision checkpoints

Confirmed direction is not reopened by default. Resolve exact implementation/balance before the relevant batch; present options where tradeoffs materially change gameplay.

| Checkpoint | Still open |
|---|---|
| Opening | Flint loot semantics, stone recipes, Hearth exact circle/UI/fuel/ash/brick recipe, partial sleep, cloth and food queue limits |
| Equipment | Alloy ratios, ore levels/rates, stats, silver target tags, shield fraction/template, Mace/Trident acquisition/renewability, Glider |
| Enchanting | Full catalyst map, bookshelf thresholds, per-effect caps, retained generic effects, iron/silver/steel exceptions, cost/repair/migration |
| Civilization | Witness/property rules, trust recovery, raid cooldown/UI, manor fallback, regional density and roads |
| Supernatural | Censer obstruction/radius/configuration, Bell cooldown, golem tasks/state, amethyst source acquisition, White Root growth, Rot recovery |
| Dimensions | Abbey restoration, Ember yield, frame identity and stranded recovery, Cinder conversion quantities, End gateway/return/respawn |
| Presentation | Exact names/assets, recipe-book visibility, debug permissions, hidden advancement criteria, performance and accessibility |
| Deferred experiment | Black Salt proximity/carrying enchantment nullification; no production implementation unless separately approved after playtesting |

User-proposed numerical targets: two cloth for permanent beds, 10% zombie armor piercing, 40% Iron Golem resistance, 100% correctly blocked shield-eligible damage for Padded Shield, Ender Quartz up to +2 levels. Clarify semantics and balance rather than silently substitute values. Earlier 65% ordinary shield, 5–8-block Censer radius, 3×3 Scythe, 3×3 Hearth ring and estimated playthrough hours are illustrative, not locked requirements.

## 5. Definition of done for every milestone

- Trace changed behavior to GAME_DESIGN sections and accepted scope; label prototypes and outstanding decisions.
- Build/datagen/tests run using actual repository tasks; record exact commands/results, pre-existing failures and unrun tests.
- Recipes, tags, loot, advancements, translations, models/textures/sounds and generated resources consistent with code. No duplicate authored/generated conflicting data.
- Server authority, client presentation, transactions, persistence, unload/reload, death/reconnect, chunk borders and multiplayer reviewed as relevant.
- No unbounded scans/forced loads, registry or save breakage without explicit migration, or unrelated code changes.
- Playable survival slice tested; expected behavior and counterplay observed, not inferred from successful compilation. Test legitimate alternate routes, loss/recovery, early discovery and player relocation.
- No unapproved mechanic explanations or mod branding. Environmental clue and feedback assets implemented with mechanics, not postponed indefinitely.
- Deliver concise change report: exact paths, verification evidence, blockers, deviations, remaining balance questions and smallest next bounded batch.

## 6. Suggested initial prompt for Codex

> Read GAME_DESIGN.md and IMPLEMENTATION_PLAN.md in full. Treat the consolidated 3 December 2026 design as authoritative over earlier drafts and exploratory suggestions. Perform Phase 0 only against the current indev working tree: inventory actual implementation and assets, produce a reconciliation matrix with exact source paths, identify conflicting mechanics and save-sensitive changes, run baseline verification tasks where feasible, and propose the smallest Phase 1A batch. Preserve existing user changes. Do not implement the entire design, change gameplay, or begin Nether/End work. Distinguish confirmed design, prototypes, open details and historical source evidence. Explicitly keep the expanded Black Salt enchantment-nullification idea deferred. Report exact commands, results and blockers.
