package com.haugen.redux.worldgen.continent;

/**
 * Pure coordinate geography. No chunk reads, mutable RNG, world references or generation-order state.
 * Noise is smooth value noise with independent salted channels. All lengths are in blocks.
 */
public final class ContinentalModel {
    public static final int RIVER_CHANNEL_RADIUS = 30;
    public record Continent(int x, int z, double centerX, double centerZ, double radiusX, double radiusZ, long identity) {}
    public record Sample(Continent continent, double mainlandDistance, double continentalness,
                         double temperature, double humidity, double erosion, double weirdness,
                         double mountains, double riverDistance) {}
    private static final int CACHE_SIZE = 2048;
    private static final int CONTINENT_CACHE_SIZE = 32;
    private static final class Cache {
        final long[] keys = new long[CACHE_SIZE];
        final Sample[] samples = new Sample[CACHE_SIZE];
        final Continent[] continents = new Continent[CONTINENT_CACHE_SIZE];
    }
    private final long seed;
    private final ContinentSettings settings;
    private final int spacingX, spacingZ;
    private final double corridorX, corridorZ;
    private final ThreadLocal<Cache> cache = ThreadLocal.withInitial(Cache::new);

    public ContinentalModel(long seed, ContinentSettings settings) {
        this.seed = seed;
        this.settings = settings;
        spacingX = settings.spacingX();
        spacingZ = settings.spacingZ();
        corridorX = spacingX * 0.5 - settings.oceanGap() * 0.35;
        corridorZ = spacingZ * 0.5 - settings.oceanGap() * 0.35;
    }
    public ContinentSettings settings() { return settings; }

    /** Sparse, seeded discovery patches; independent of chunk order and ordinary cave depth. */
    public double exposedCaveStrength(int x, int z) {
        if (settings.exposedCaveChance() == 0) return 0;
        int spacing = settings.exposedCaveSpacing();
        int cellX = Math.floorDiv(x, spacing), cellZ = Math.floorDiv(z, spacing);
        double strength = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            int cx = cellX + dx, cz = cellZ + dz;
            long identity = hash(seed ^ (long) cx * 341873128712L ^ (long) cz * 132897987541L ^ 0x636176655f736974L);
            if (unit(identity, 70) >= settings.exposedCaveChance()) continue;
            double centerX = cx * (double) spacing + spacing * (0.25 + unit(identity, 71) * 0.5);
            double centerZ = cz * (double) spacing + spacing * (0.25 + unit(identity, 72) * 0.5);
            double radius = settings.exposedCaveRadius() * (0.8 + unit(identity, 73) * 0.4);
            strength = Math.max(strength, 1 - smooth(radius * 0.2, radius, Math.hypot(x - centerX, z - centerZ)));
        }
        return strength;
    }
    public int cellX(double x) { return (int) Math.floor(x / spacingX + 0.5); }
    public int cellZ(double z) { return (int) Math.floor(z / spacingZ + 0.5); }

    public Continent continent(int x, int z) {
        var continents = cache.get().continents;
        long id = hash(seed ^ (long) x * 341873128712L ^ (long) z * 132897987541L);
        int slot = (int) id & (CONTINENT_CACHE_SIZE - 1);
        var continent = continents[slot];
        if (continent != null && continent.x() == x && continent.z() == z) return continent;
        // Each continent is centered near its lattice cell, including the one near spawn.
        continent = new Continent(x, z, (double) x * spacingX + signed(id, 1) * 320,
                (double) z * spacingZ + signed(id, 2) * 320,
                settings.width() * (0.44 + unit(id, 3) * 0.12),
                settings.length() * (0.44 + unit(id, 4) * 0.12), id);
        continents[slot] = continent;
        return continent;
    }

    public Sample sample(int x, int z) {
        long key = (long) x << 32 ^ (z & 0xffffffffL);
        int slot = (int) hash(key) & (CACHE_SIZE - 1);
        Cache local = cache.get();
        if (local.samples[slot] != null && local.keys[slot] == key) return local.samples[slot];
        Sample result = compute(x, z);
        local.keys[slot] = key;
        local.samples[slot] = result;
        return result;
    }

    private Sample compute(int x, int z) {
        int cellX = cellX(x), cellZ = cellZ(z);
        double warpX = noise(x, z, 1900, 10) * 440;
        double warpZ = noise(x, z, 1900, 11) * 440;
        double coast = noise(x, z, 1400, 12) * 0.18 + noise(x, z, 420, 13) * 0.06;
        Continent owner = continent(cellX, cellZ);
        double distance = Math.min(corridorBound(x, z, cellX, cellZ), coastEdge(x + warpX, z + warpZ, coast, owner));
        // Nine cells suffice even at maximum shape distortion; owner changes only offshore.
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (dx == 0 && dz == 0) continue;
            // The ocean corridor caps the edge regardless of the warped coastline. Start with the
            // local continent so most neighbors can be ruled out without evaluating their shape.
            double bound = corridorBound(x, z, cellX + dx, cellZ + dz);
            boolean earlier = dx < owner.x() - cellX || (dx == owner.x() - cellX && dz < owner.z() - cellZ);
            if (bound < distance || (bound == distance && !earlier)) continue;
            Continent candidate = continent(cellX + dx, cellZ + dz);
            double edge = Math.min(bound, coastEdge(x + warpX, z + warpZ, coast, candidate));
            if (edge > distance || (edge == distance && earlier)) { distance = edge; owner = candidate; }
        }
        double landDistance = distance;
        // Small, low islands and archipelagos. Keep their height separate from the major mainland mask.
        double islandThreshold = 0.70 - Math.max(0, noise(x, z, 2600, 16)) * 0.45;
        double islands = (noise(x, z, 330, 14) - islandThreshold) * 2600;
        landDistance = Math.max(landDistance, islands);
        // Rare broad inland lakes leave the near-spawn longitude clear.
        double lake = noise(x, z, 620, 15);
        double lakeMask = smooth(400, 800, distance)
                * smooth(owner.radiusX() * 0.22, owner.radiusX() * 0.35, Math.abs(x - owner.centerX()));
        landDistance = mix(landDistance, Math.min(landDistance, (0.76 - lake) * 6000), lakeMask);
        double continents = clamp(-0.11 + landDistance / (landDistance < 0 ? 1250 : 2500), -0.95, 0.72);
        // The original rare-island climate cells use C < -1.05. Reserve that range for
        // isolated offshore island cores; using it on mainland would confuse ocean separation.
        double rareProvince = smooth(0.55, 0.75, noise(x, z, 4100, 51)) * (1 - smooth(-1200, -500, distance));
        if (rareProvince > 0) {
            double islandContinents = -0.95 - 0.17 * smooth(-60, 180, islands);
            continents = mix(continents, islandContinents, rareProvince);
        }
        double localX = x - owner.centerX(), localZ = z - owner.centerZ();
        double latitude = localZ / owner.radiusZ();
        double bend = noise(x, z, settings.climateScale(), 20) * 0.13;
        double temperature = latitude * 1.2 + bend + signed(owner.identity(), 6) * 0.04;
        double humidity = clamp(noise(x, z, settings.humidityScale(), 21) * 1.5
                + noise(x, z, settings.humidityScale() * 2.8, 22) * 0.3 + signed(owner.identity(), 7) * 0.18, -1, 1);
        double mountains = mountainBelt(owner, localX, localZ) * smooth(80, 1050, landDistance);
        // Two continuous drainage corridors traverse the mainland to both coasts.
        double river = Double.MAX_VALUE;
        for (int branch = -1; branch <= 1; branch += 2) {
            double riverZ = branch * owner.radiusZ() * 0.36 + localX * signed(owner.identity(), 10 + branch) * 0.12
                    + noise(x, (int) owner.centerZ(), 1300, 30 + branch) * 250;
            river = Math.min(river, Math.abs(localZ - riverZ));
        }
        double valley = 1 - smooth(35, 330, river);
        mountains *= 1 - valley;
        double erosion = mix(0.42 + noise(x, z, 1000, 25) * 0.48 + valley * 0.25,
                -0.78 + noise(x, z, 560, 28) * 0.16, smooth(0, 0.95, mountains));
        double rockyCoast = (1 - smooth(0, 650, Math.abs(distance))) * smooth(0.05, 0.65, noise(x, z, 1200, 27));
        erosion = clamp(erosion - rockyCoast * 1.1, -1, 1);
        double regional = noise(x, z, 1000, 26);
        double weirdness = (regional < 0 ? -1 : 1) * (0.22 + Math.abs(regional) * 0.72);
        double crest = 0.66 + noise(x, z, 310, 29) * 0.14;
        weirdness = mix(weirdness, Math.copySign(crest, weirdness), smooth(0.22, 0.84, mountains));
        weirdness *= 1 - valley;
        // A local lapse rate follows the terrain-producing mountain belt, including southern alpine regions.
        temperature = clamp(temperature - mountains * 0.65, -1, 1);
        return new Sample(owner, distance, continents, temperature, humidity, erosion, weirdness, mountains, river);
    }

    private double mountainBelt(Continent owner, double localX, double localZ) {
        long id = owner.identity();
        double angle = signed(id, 8) * 1.15;
        double sin = Math.sin(angle), cos = Math.cos(angle);
        double along = localZ * cos + localX * sin;
        double across = localX * cos - localZ * sin;
        double axis = owner.radiusX() * signed(id, 9) * 0.16
                + noise(along, owner.centerZ(), 2300, 23) * 1250
                + noise(along, owner.centerX(), 720, 52) * 310;
        double width = 860 + noise(along, owner.centerZ(), 1250, 53) * 250;
        // Vary both sides independently so some sections climb through foothills and others rise sharply.
        width += Math.tanh((across - axis) / 240) * noise(along, owner.centerX(), 980, 54) * 300;
        double ridge = 1 - smooth(15, width, Math.abs(across - axis));
        double relief = 0.82 + noise(along, owner.centerX(), 1150, 24) * 0.16;
        double saddle = smooth(0.18, 0.76, noise(along, owner.centerZ(), 420, 55));
        return ridge * relief * (1 - 0.76 * saddle);
    }

    private double corridorBound(int x, int z, int cellX, int cellZ) {
        return Math.min(corridorX - Math.abs(x - (double) cellX * spacingX),
                corridorZ - Math.abs(z - (double) cellZ * spacingZ));
    }

    private static double coastEdge(double x, double z, double coast, Continent continent) {
        double u = (x - continent.centerX()) / continent.radiusX();
        double v = (z - continent.centerZ()) / continent.radiusZ();
        // Shear changes the orientation of peninsulas without rotating latitude.
        u += signed(continent.identity(), 5) * 0.26 * v;
        double angle = Math.atan2(v, u);
        double lobes = 0.12 * Math.sin(angle * 3 + unit(continent.identity(), 40) * 6.28)
                + 0.08 * Math.cos(angle * 2 + unit(continent.identity(), 41) * 6.28);
        return (1 + coast + lobes - Math.sqrt(u * u + v * v)) * Math.min(continent.radiusX(), continent.radiusZ());
    }

    public double noise(double x, double z, double scale, int channel) {
        double u = x / scale, v = z / scale;
        int ix = (int) Math.floor(u), iz = (int) Math.floor(v);
        double tx = smooth(0, 1, u - ix), tz = smooth(0, 1, v - iz);
        return mix(mix(lattice(ix, iz, channel), lattice(ix + 1, iz, channel), tx),
                mix(lattice(ix, iz + 1, channel), lattice(ix + 1, iz + 1, channel), tx), tz);
    }
    private double lattice(int x, int z, int channel) {
        return signed(seed ^ (long) x * 341873128712L ^ (long) z * 132897987541L, channel);
    }
    private static long hash(long value) {
        value = (value ^ (value >>> 30)) * 0xbf58476d1ce4e5b9L;
        value = (value ^ (value >>> 27)) * 0x94d049bb133111ebL;
        return value ^ (value >>> 31);
    }
    private static double unit(long value, int salt) { return (hash(value + salt * 0x9e3779b97f4a7c15L) >>> 11) * 0x1.0p-53; }
    private static double signed(long value, int salt) { return unit(value, salt) * 2 - 1; }
    public static double clamp(double value, double min, double max) { return Math.max(min, Math.min(max, value)); }
    private static double mix(double a, double b, double t) { return a + (b - a) * t; }
    private static double smooth(double min, double max, double value) {
        double t = clamp((value - min) / (max - min), 0, 1);
        return t * t * (3 - 2 * t);
    }
}
