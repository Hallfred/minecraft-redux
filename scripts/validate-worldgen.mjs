import fs from 'node:fs';
import path from 'node:path';
import assert from 'node:assert/strict';

// Include Java entry points: biome JSON alone misses saplings and Fabric biome modifications.
export function auditWorldgen(root, owners, known) {
  const read = file => JSON.parse(fs.readFileSync(file, 'utf8').replace(/^\uFEFF/, ''));
  const features = new Map();
  const biomes = new Map();
  for (const [resource, file] of owners) {
    const match = resource.match(/^data\/minecraft-redux\/worldgen\/(configured_feature|placed_feature|biome)\/(.+)\.json$/);
    if (!match) continue;
    const [, type, name] = match;
    (type === 'biome' ? biomes : features).set(`${type}:${name}`, { file, data: read(file) });
  }
  const requireFeature = (type, ref, source) => {
    const [namespace, name] = ref.includes(':') ? ref.split(':') : ['minecraft', ref];
    assert(known.has(`data/${namespace}/worldgen/${type}/${name}.json`),
      `Missing ${type} ${ref}, referenced by ${path.relative(root, source)}`);
    return namespace === 'minecraft-redux' ? `${type}:${name}` : null;
  };
  const edges = new Map();
  // Feature codecs use configured holders at the root of a placed feature, and placed holders inside configurations.
  const placedRefs = (value, source, result, field = '') => {
    if (typeof value === 'string' && ['feature', 'default', 'features'].includes(field)) {
      const key = requireFeature('placed_feature', value, source);
      if (key) result.add(key);
    } else if (Array.isArray(value)) value.forEach(child => placedRefs(child, source, result, field));
    else if (value && typeof value === 'object') {
      // An inline placed feature's feature field refers to a configured feature.
      if ('placement' in value && 'feature' in value) {
        if (typeof value.feature === 'string') {
          const key = requireFeature('configured_feature', value.feature, source);
          if (key) result.add(key);
        } else placedRefs(value.feature?.config, source, result);
      } else for (const [key, child] of Object.entries(value)) placedRefs(child, source, result, key);
    }
  };
  for (const [key, { file, data }] of features) {
    const refs = new Set();
    if (key.startsWith('placed_feature:')) {
      if (typeof data.feature === 'string') {
        const ref = requireFeature('configured_feature', data.feature, file);
        if (ref) refs.add(ref);
      } else placedRefs(data.feature?.config, file, refs);
    } else placedRefs(data.config, file, refs);
    edges.set(key, refs);
  }

  const used = new Set();
  const mark = key => {
    if (!key || used.has(key)) return;
    used.add(key);
    for (const ref of edges.get(key) ?? []) mark(ref);
  };
  const registry = fs.readFileSync(path.join(root, 'src/main/java/com/haugen/redux/registry/ReduxBiomes.java'), 'utf8');
  const roster = [...registry.matchAll(/= register\("([a-z_]+)", Biomes\.[A-Z_]+\)/g)].map(match => match[1]).sort();
  assert.deepEqual([...biomes.keys()].map(key => key.slice(6)).sort(), roster, 'Biome JSON must match the registered roster');
  for (const [key, { file, data }] of biomes) {
    const allFeatures = data.features.flat();
    assert.equal(new Set(allFeatures).size, allFeatures.length, `${key}: duplicate placed feature`);
    for (const ref of data.features.flat()) mark(requireFeature('placed_feature', ref, file));
    const name = key.slice(6);
    for (const [stage, pass] of [[0, 'terrain'], [9, 'vegetation']]) {
      const feature = `theme_${name}_${pass}`;
      assert(data.features[stage].includes(`minecraft-redux:${feature}`), `${name}: missing ${pass} pass`);
      const config = features.get(`configured_feature:${feature}`)?.data.config;
      assert.equal(config?.theme, name, `${name}: wrong feature theme`);
      assert.equal(config?.terrain ?? false, pass === 'terrain', `${name}: wrong feature pass`);
    }
  }
  for (const [resource, file] of owners) {
    if (!/^data\/[^/]+\/tags\/worldgen\/biome\/.+\.json$/.test(resource)) continue;
    for (const value of read(file).values) {
      const ref = typeof value === 'string' ? value : value.id;
      if (ref.startsWith('minecraft-redux:') && (typeof value === 'string' || value.required !== false))
        assert(biomes.has(`biome:${ref.slice(16)}`), `${resource}: unknown required biome ${ref}`);
    }
  }
  const walk = dir => fs.readdirSync(dir, { withFileTypes: true }).flatMap(entry =>
    entry.isDirectory() ? walk(path.join(dir, entry.name)) : [path.join(dir, entry.name)]);
  for (const file of walk(path.join(root, 'src/main/java')).filter(file => file.endsWith('.java'))) {
    for (const match of fs.readFileSync(file, 'utf8').matchAll(/"([^"\r\n]+)"/g)) {
      const name = match[1].replace(/^minecraft-redux:/, '');
      for (const type of ['configured_feature', 'placed_feature']) {
        if (features.has(`${type}:${name}`)) mark(`${type}:${name}`);
      }
    }
  }
  const unused = [...features].filter(([key]) => !used.has(key)).map(([, value]) => path.relative(root, value.file));
  assert.equal(unused.length, 0, `Unreachable feature data (check Java/dynamic entry points before deleting):\n${unused.join('\n')}`);
  console.log(`Validated ${biomes.size} registered biomes and ${features.size} reachable features; no dangling feature references.`);
}
