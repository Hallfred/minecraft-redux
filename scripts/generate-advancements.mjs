// Authored advancement catalog. Run the Gradle generateAdvancements task.
import { mkdirSync, readFileSync, writeFileSync, readdirSync, unlinkSync } from 'node:fs';
const check = process.argv.includes('--check');
const emitted = new Set();
const emit = (path, text) => {
  emitted.add(path);
  if (check) {
    let actual; try { actual = readFileSync(path, 'utf8').replaceAll('\r\n', '\n'); } catch {}
    if (actual !== text) throw new Error('Stale advancement output: ' + path + '. Run the Gradle generateAdvancements task.');
  } else writeFileSync(path, text);
};
const ns = 'minecraft-redux:';
const id = s => s.includes(':') ? s : 'minecraft:' + s;
const trigger = (name, conditions = {}) => ({ trigger: id(name), conditions });
const impossible = () => trigger('impossible');
const inventory = item => trigger('inventory_changed', { items: [{ items: item.startsWith('#') ? item : [id(item)] }] });
const craft = recipe => trigger('recipe_crafted', { recipe_id: id(recipe) });
const location = loc => trigger('location', { player: { location: loc } });
const kill = (type, extra = {}) => trigger('player_killed_entity', { entity: { type: type.startsWith('#') ? type : id(type) }, ...extra });
const equip = (material, full = false) => {
  const slots = { head: 'helmet', chest: 'chestplate', legs: 'leggings', feet: 'boots' };
  if (full) return trigger('tick', { player: { equipment: Object.fromEntries(Object.entries(slots).map(([k,v]) => [k,{items:[id(material+'_'+v)]}])) } });
  return Object.fromEntries(Object.entries(slots).map(([k,v]) => [k,trigger('tick', {player:{equipment:{[k]:{items:[id(material+'_'+v)]}}}})]));
};
const rows = [];
function add(key, title, parent, description, icon, x, y, criteria, frame='task', all=false, placeholder=false) {
  if (criteria.trigger) criteria = { completed: criteria };
  rows.push({key,title,parent,description,icon,x,y,criteria,frame,all,placeholder});
}
add('root','Minecraft Redux',null,'A wider world awaits.', 'grass_block',0,0,trigger('tick'));
// A: homesteading, upper left.
add('getting_wood','Getting Wood','root','Obtain any Log','oak_log',-2,0,inventory('#minecraft:logs'));
add('benchmarking','Benchmarking','getting_wood','Craft a Crafting Table','crafting_table',-4,0,craft('crafting_table'));
add('time_to_mine','Time to Mine!','benchmarking','Craft a Wooden Pickaxe','wooden_pickaxe',-6,0,craft('wooden_pickaxe'));
add('getting_an_upgrade','Getting an Upgrade','time_to_mine','Craft a Stone Pickaxe','stone_pickaxe',-8,0,craft('stone_pickaxe'));
add('hot_topic','Hot Topic','getting_an_upgrade','Craft a Furnace','furnace',-8,2,craft('furnace'));
const litCampfire = block => trigger('item_used_on_block', {location:[{condition:'minecraft:block_state_property',block:'minecraft:'+block,properties:{lit:'true'}},{condition:'minecraft:match_tool',predicate:{items:['minecraft:flint_and_steel','minecraft:fire_charge']}}]});
const placeCampfire = block => trigger('placed_block', {location:[{condition:'minecraft:block_state_property',block:'minecraft:'+block,properties:{lit:'true'}}]});
add('light_in_the_darkness','Light in the Darkness','benchmarking','Light or place a lit Campfire','campfire',-6,-2,{campfire:litCampfire('campfire'),soul_campfire:litCampfire('soul_campfire'),place_campfire:placeCampfire('campfire'),place_soul_campfire:placeCampfire('soul_campfire')});
add('sweet_dreams','Sweet Dreams','benchmarking','Sleep in a Bed','red_bed',-4,-2,trigger('slept_in_bed'));
const hoes = ['wooden','stone','iron','golden','diamond','netherite'];
add('time_to_farm','Time to Farm!','benchmarking','Craft a Hoe','wooden_hoe',-4,-4,Object.fromEntries(hoes.map(m=>[m,craft(m+'_hoe')])));
add('bake_bread','Bake Bread','time_to_farm','Craft Bread','bread',-6,-4,craft('bread'));
add('repopulation','Repopulation','time_to_farm','Breed two animals','wheat',-2,-4,trigger('bred_animals'));
add('delicious_fish','Delicious Fish','time_to_farm','Cook a Fish',ns+'cooked_fish',-4,-6,impossible());
// Use the fishing catalog rather than a second species list. Axolotls are amphibians.
const fishes = JSON.parse(readFileSync('src/main/resources/redux/matcha/food-and-fishing.json','utf8')).fishes.filter(f => f.id !== 'minecraft:axolotl_bucket');
add('master_angler','Master Angler','delicious_fish','Catch every species of fish','fishing_rod',-6,-6,Object.fromEntries(fishes.map(f=>[f.id,trigger('fishing_rod_hooked',{item:{items:[f.id]},entity:{type:'minecraft:fishing_bobber'}})])),'challenge',true);
add('the_lie','The Lie','bake_bread','Craft a Cake','cake',-8,-4,craft('cake'));
add('when_pigs_fly','When Pigs Fly','repopulation','Ride a Pig off a cliff at least five blocks high','saddle',-2,-6,impossible(),'challenge');
// B: mining and equipment.
add('acquire_hardware','Acquire Hardware','hot_topic','Obtain an Iron Ingot','iron_ingot',-8,4,inventory('iron_ingot'));
add('suit_up','Suit Up','acquire_hardware','Equip a piece of Iron Armor','iron_chestplate',-10,4,equip('iron'));
add('getting_serious','Getting Serious','acquire_hardware','Craft an Iron Pickaxe','iron_pickaxe',-8,6,craft('iron_pickaxe'));
add('under_pressure','Under Pressure','hot_topic','Smelt Copper','copper_ingot',-10,2,impossible());
add('light_the_way','Light the Way','under_pressure','Craft a Copper Lantern','lantern',-12,2,impossible(),'task',false,true);
add('silver_lining','Silver Lining','hot_topic','Obtain a Silver Ingot','iron_ingot',-10,0,impossible(),'task',false,true);
add('monsters_bane',"Monster's Bane",'silver_lining','Kill an undead creature with a Silver Sword',ns+'silver_sword',-12,0,kill('#minecraft:undead',{player:{equipment:{mainhand:{items:[ns+'silver_sword']}}},killing_blow:{is_direct:true}}));
add('steel_yourself','Steel Yourself','acquire_hardware','Produce a Steel Ingot',ns+'steel_ingot',-12,4,impossible());
add('tools_of_the_trade','Tools of the Trade','steel_yourself','Craft any specialized Steel tool',ns+'steel_mattock',-14,4,{mattock:craft(ns+'steel_mattock'),bow:craft(ns+'compound_bow'),shears:craft('shears')});
add('jack_of_all_trades','Jack of All Trades','tools_of_the_trade','Craft a Mattock, Compound Bow, Scythe, and Snow Shovel',ns+'compound_bow',-16,4,{mattock:craft(ns+'steel_mattock'),bow:craft(ns+'compound_bow'),scythe:impossible(),snow_shovel:impossible()},'challenge',true,true);
add('on_a_rail','On a Rail','getting_serious','Travel at least 1,000 blocks from your starting point in one Minecart ride','rail',-10,6,impossible(),'challenge');
add('digging_deeper','Digging Deeper','getting_serious','Descend below Y=-40','deepslate',-8,8,location({position:{y:{max:-40.00001}}}));
add('diamonds','DIAMONDS!','digging_deeper','Obtain a Diamond','diamond',-10,8,inventory('diamond'),'goal');
add('cover_me_with_diamonds','Cover Me With Diamonds','diamonds','Equip a full set of Diamond Armor','diamond_chestplate',-12,8,equip('diamond',true),'goal');
add('enchanter','Enchanter','diamonds','Enchant an item','enchanting_table',-10,10,trigger('enchanted_item'));
add('librarian','Librarian','enchanter','Craft a Bookshelf','bookshelf',-12,10,craft('bookshelf'));
add('overpowered','Overpowered','enchanter','Eat an Enchanted Golden Apple','enchanted_golden_apple',-10,12,trigger('consume_item',{item:{items:['minecraft:enchanted_golden_apple']}}),'challenge');
// C: combat and exploration.
add('time_to_strike','Time to Strike!','benchmarking','Craft a Sword','wooden_sword',2,-2,Object.fromEntries(hoes.map(m=>[m,craft(m+'_sword')])));
add('monster_hunter','Monster Hunter','time_to_strike','Kill a hostile mob','rotten_flesh',4,-2,kill('#minecraft-redux:advancement_hostiles'));
add('sniper_duel','Sniper Duel','monster_hunter','Kill a Skeleton with an arrow from at least 50 blocks away','bow',6,-4,trigger('player_killed_entity',{entity:{type:'minecraft:skeleton',distance:{horizontal:{min:50}}},killing_blow:{direct_entity:{type:'#minecraft:arrows'}}}),'challenge');
add('overkill','Overkill','monster_hunter','Deal at least nine hearts of damage in one attack','diamond_sword',6,-2,trigger('player_hurt_entity',{damage:{taken:{min:18},type:{is_direct:true,direct_entity:{type:'minecraft:player'}}}}),'challenge');
add('a_wider_world','A Wider World','benchmarking','Discover a new biome','map',2,0,location({biomes:'#minecraft-redux:advancement_biomes'}));
const biomes = ['marsh','bamboo_wetlands','golden_wilds','cypress_fields','marble_cliffs','alpine_massif','alpine_meadows','tropical_basin','scorched_dunes','grapevine_fields','ancient_forest','charred_forest','petrified_badlands','tundra','lichen_woodlands','calanchi'];
// The server expands this from the loaded biome registry, including other mods and datapacks.
add('adventuring_time','Adventuring Time','a_wider_world','Visit every biome in the World','diamond_boots',4,0,impossible(),'challenge',true);
add('civilization','Civilization!','a_wider_world','Trade with a Villager','emerald',4,2,trigger('villager_trade'));
add('forgotten_knowledge','Forgotten Knowledge','a_wider_world','Discover a rare equipment schematic in a structure','paper',6,2,impossible(),'task',false,true);
add('cold_reception','Cold Reception','a_wider_world','Defeat an Iceologer',ns+'totem_of_freezing',4,4,kill(ns+'iceologer'),'goal');
add('smoke_and_mirrors','Smoke and Mirrors','a_wider_world','Defeat an Illusioner',ns+'totem_of_illusion',6,4,kill(ns+'illusioner'),'goal');
add('something_in_the_water','Something in the Water','a_wider_world','Defeat a Barnacle',ns+'barnacle_tooth',8,4,{barnacle:kill(ns+'barnacle')});
add('into_the_deep_dark','Into the Deep Dark','digging_deeper','Discover the Deep Dark','sculk',-4,8,location({biomes:'minecraft:deep_dark'}));
add('ancient_history','Ancient History','into_the_deep_dark','Enter an Ancient City','sculk_catalyst',-2,8,location({structures:'minecraft:ancient_city'}));
add('the_warden','The Warden','ancient_history','Defeat a Warden','sculk_shrieker',0,8,kill('warden'),'challenge');
// D: Nether.
add('we_need_to_go_deeper','We Need to Go Deeper','acquire_hardware','Enter the Nether','obsidian',0,12,trigger('changed_dimension',{to:'minecraft:the_nether'}),'goal');
add('return_to_sender','Return to Sender','we_need_to_go_deeper','Kill a Ghast with its own fireball','fire_charge',-4,14,kill('ghast',{killing_blow:{direct_entity:{type:'minecraft:fireball'}}}),'challenge');
add('into_fire','Into Fire','we_need_to_go_deeper','Obtain a Blaze Rod','blaze_rod',0,14,inventory('blaze_rod'));
add('blazing_fury','Blazing Fury','into_fire','Defeat a Wildfire',ns+'wildfire_crown',-2,16,kill(ns+'wildfire'),'goal');
add('local_brewery','Local Brewery','into_fire','Brew a Potion','potion',0,16,trigger('brewed_potion'));
add('hidden_in_debris','Hidden in Debris','we_need_to_go_deeper','Obtain Ancient Debris','ancient_debris',2,14,inventory('ancient_debris'));
add('cover_me_in_debris','Cover Me in Debris','hidden_in_debris','Equip a full set of Netherite Armor','netherite_chestplate',2,16,equip('netherite',true),'challenge');
add('eye_spy','Eye Spy','into_fire','Locate a Stronghold','ender_eye',0,18,location({structures:'minecraft:stronghold'}),'goal');
add('the_beginning_question','The Beginning?','we_need_to_go_deeper','Summon the Wither','wither_skeleton_skull',4,14,trigger('summoned_entity',{entity:{type:'minecraft:wither'}}));
add('the_beginning','The Beginning.','the_beginning_question','Defeat the Wither','nether_star',4,16,kill('wither'),'goal');
add('beaconator','Beaconator','the_beginning','Construct a fully powered Beacon','beacon',4,18,trigger('construct_beacon',{level:{min:4}}),'challenge');
// E: End.
add('the_end_question','The End?','eye_spy','Enter the End','end_stone',0,20,trigger('changed_dimension',{to:'minecraft:the_end'}),'goal');
add('stranger_in_a_strange_land','Stranger in a Strange Land','the_end_question','Obtain or eat a Chorus Fruit','chorus_fruit',0,22,{obtain:inventory('chorus_fruit'),eat:trigger('consume_item',{item:{items:['minecraft:chorus_fruit']}})});
add('beyond_lapis','Beyond Lapis','stranger_in_a_strange_land','Enchant equipment using the new End mineral','enchanting_table',-2,24,impossible(),'task',false,true);
add('journey_to_the_center','Journey to the Center','stranger_in_a_strange_land','Reach the Central End Island','ender_pearl',0,24,location({dimension:'minecraft:the_end',position:{x:{min:-128,max:128},z:{min:-128,max:128}}}),'goal');
add('the_end','The End.','journey_to_the_center','Defeat the Ender Dragon','dragon_head',0,26,kill('ender_dragon'),'goal');
add('city_at_the_end_of_the_world','City at the End of the World','the_end','Discover an End City','purpur_block',0,28,location({structures:'minecraft:end_city'}));
add('skys_the_limit',"Sky's the Limit",'city_at_the_end_of_the_world','Obtain an Elytra','elytra',0,30,inventory('elytra'),'goal');
add('the_end_again','The End... Again...','the_end','Respawn the Ender Dragon','end_crystal',2,28,trigger('summoned_entity',{entity:{type:'minecraft:ender_dragon'}}),'challenge');
const dir = 'src/main/resources/data/minecraft-redux/advancement/redux';
if (!check) mkdirSync(dir,{recursive:true});
for (const r of rows) {
  const keys = Object.keys(r.criteria);
  const data = {
    ...(r.parent ? {parent:ns+'redux/'+r.parent}:{}),
    display:{icon:{id:id(r.icon)},title:{text:r.title},description:{text:r.description+(r.placeholder?' (Coming soon)':'')},frame:r.frame,show_toast:r.key!=='root',announce_to_chat:r.key!=='root',hidden:r.frame==='challenge',...(r.key==='root'?{background:'minecraft:textures/gui/advancements/backgrounds/stone.png'}:{})},
    criteria:r.criteria, requirements:r.all?keys.map(k=>[k]):[keys], redux_position:[r.x,r.y],
    ...(r.key==='adventuring_time'?{redux_all_biomes:true}:{})
  };
  emit(dir+'/'+r.key+'.json',JSON.stringify(data,null,2)+'\n');
}
const tag = (kind,name,values) => {const p=`src/main/resources/data/minecraft-redux/tags/${kind}`;if (!check) mkdirSync(p,{recursive:true});emit(`${p}/${name}.json`,JSON.stringify({replace:false,values},null,2)+'\n');};
tag('worldgen/biome','advancement_biomes',[...biomes,'wooded_marble_cliffs'].map(b=>ns+b));
tag('entity_type','advancement_hostiles',['blaze','bogged','breeze','cave_spider','creeper','drowned','elder_guardian','ender_dragon','endermite','evoker','ghast','guardian','hoglin','husk','magma_cube','phantom','piglin_brute','pillager','ravager','shulker','silverfish','skeleton','slime','spider','stray','vex','vindicator','warden','witch','wither','wither_skeleton','zoglin','zombie','zombie_villager'].map(id).concat(['barnacle','iceologer','illusioner','wildfire'].map(s=>ns+s)));
for (const file of readdirSync(dir).filter(file => file.endsWith('.json'))) {
  const path = dir + '/' + file;
  if (emitted.has(path)) continue;
  if (check) throw new Error('Stale advancement output: ' + path + '. Run the Gradle generateAdvancements task.');
  unlinkSync(path);
}
console.log((check ? "Verified " : "Wrote ") + rows.length + " advancements, including the root.");
