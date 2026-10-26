// Checks placeholder parents/textures against the local Minecraft jars, and rejects duplicate packaged resources.
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import assert from 'node:assert/strict';
import { auditWorldgen } from './validate-worldgen.mjs';
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const walk = dir => fs.existsSync(dir) ? fs.readdirSync(dir, { withFileTypes: true }).flatMap(x => x.isDirectory() ? walk(path.join(dir, x.name)) : [path.join(dir, x.name)]) : [];
const roots = ['src/main/resources', 'src/main/generated', 'src/client/resources'].map(p => path.join(root, p));
const known = new Set();
const owners = new Map();
for (const base of roots) for (const file of walk(base)) {
  const rel = path.relative(base, file).replaceAll('\\', '/');
  if (rel.startsWith('.cache/') || rel.startsWith('META-INF/')) continue;
  if (owners.has(rel)) throw new Error(`Duplicate packaged resource: ${rel}`);
  owners.set(rel, file); known.add(rel);
}
const jars = walk(path.join(root, '.gradle/loom-cache/minecraftMaven')).filter(x => x.endsWith('.jar') && !x.includes('-sources'));
if (!jars.length) throw new Error('Run Gradle once to populate the local Minecraft jars.');
for (const jar of jars) {
  for (const entry of execFileSync('jar', ['tf', jar], { encoding: 'utf8', maxBuffer: 16 * 1024 * 1024 }).split(/\r?\n/))
    if (entry.startsWith('assets/') || entry.startsWith('data/')) known.add(entry);
}
const requireResource = (ref, type, extension, file) => {
  if (ref.startsWith('#') || !ref.includes(':')) return;
  const [namespace, name] = ref.split(':');
  const resource = `assets/${namespace}/${type}/${name}${extension}`;
  if (!known.has(resource)) throw new Error(`Missing ${resource}, referenced by ${path.relative(root, file)}`);
};
let checked = 0;
for (const [rel, file] of owners) {
  if (!rel.startsWith('assets/minecraft-redux/models/') || !file.endsWith('.json')) continue;
  const json = JSON.parse(fs.readFileSync(file, 'utf8').replace(/^\uFEFF/, ''));
  if (json.parent) requireResource(json.parent, 'models', '.json', file);
  for (const ref of Object.values(json.textures ?? {})) requireResource(ref, 'textures', '.png', file);
  for (const element of json.elements ?? []) for (const vector of [element.from, element.to])
    assert.equal(vector.length, 3, `Model coordinates must have three components: ${rel}`);
  checked++;
}
const model = name => JSON.parse(fs.readFileSync(owners.get(`assets/minecraft-redux/models/${name}.json`), 'utf8'));
let mixins = 0;
for (const [resource, file] of owners) {
  if (resource.includes('/') || !resource.endsWith('mixins.json')) continue;
  const config = JSON.parse(fs.readFileSync(file, 'utf8'));
  const classes = ['mixins', 'client', 'server'].flatMap(side => config[side] ?? [])
    .map(name => `${config.package}.${name}`);
  if (config.plugin) classes.push(config.plugin);
  for (const name of classes) {
    const source = name.replaceAll('.', '/') + '.java';
    assert(['src/main/java', 'src/client/java'].some(base => fs.existsSync(path.join(root, base, source))),
      `${resource}: missing mixin source ${name}`);
    mixins++;
  }
}
console.log(`Validated ${mixins} mixin and plugin class references.`);
assert.equal(model('block/ancient_leaves').parent, 'minecraft:block/leaves', 'Ancient leaf faces must support foliage tint');
const grass = model('block/marble_grass');
assert.equal(grass.parent, 'minecraft:block/block', 'Marble Grass needs inherited inventory display transforms');
assert.equal(model('item/marble_grass').parent, 'minecraft-redux:block/marble_grass');
for (const face of ['up', 'north', 'south', 'east', 'west'])
  assert(grass.elements.some(element => element.faces[face]?.tintindex === 0), `Marble Grass ${face} must use biome color`);
assert(grass.elements.some(element => element.faces.down && element.faces.down.tintindex === undefined), 'Marble base must remain untinted');
assert.equal(model('block/golden_grass').textures.cross, 'minecraft-redux:block/golden_grass');
assert.equal(model('item/golden_grass').textures.layer0, 'minecraft-redux:block/golden_grass');
assert.equal(model('block/charred_wood').textures.side, 'minecraft-redux:block/smoldering_log');
assert.equal(model('block/charred_wood').textures.end, 'minecraft-redux:block/smoldering_log_top');
const biomes = path.join(root, 'src/main/resources/data/minecraft-redux/worldgen/biome');
for (const file of fs.readdirSync(biomes).filter(file => file.endsWith('.json'))) {
  const biome = JSON.parse(fs.readFileSync(path.join(biomes, file), 'utf8'));
  assert.equal(biome.features.length, 11, `${file}: expected Minecraft's eleven decoration stages`);
  for (const [step, features] of biome.features.entries()) {
    assert(Array.isArray(features), `${file}: missing feature list at stage ${step}`);
    for (const feature of features) {
      assert.equal(typeof feature, 'string');
      if (feature.startsWith('minecraft:ore_')) assert.equal(step, 6, `${file}: ores must follow terrain and lakes`);
      if (feature.startsWith('minecraft:spring_')) assert.equal(step, 8, `${file}: incorrect spring stage`);
      if (/^minecraft-redux:theme_.*_terrain$/.test(feature)) assert.equal(step, 0, `${file}: terrain must precede decoration`);
      if (/^minecraft-redux:theme_.*_pools$/.test(feature)) assert.equal(step, 1, `${file}: pools must precede ores and vegetation`);
      if (feature === 'minecraft-redux:stone_pillars') assert.equal(step, 2, `${file}: pillars must precede vegetation`);
      if (feature === 'minecraft:vines') assert.equal(step, 9, `${file}: vines must follow terrain and trees`);
    }
  }
  assert(biome.features[0].includes(`minecraft-redux:theme_${file.slice(0, -5)}_terrain`), `${file}: terrain feature missing`);
}
console.log(`Validated ${checked} Redux models against local assets and Minecraft; no duplicate packaged resources.`);
auditWorldgen(root, owners, known);
