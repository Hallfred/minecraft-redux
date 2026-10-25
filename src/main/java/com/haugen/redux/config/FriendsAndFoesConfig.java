package com.haugen.redux.config;

public final class FriendsAndFoesConfig {
    public static final boolean ENABLE_BARNACLE_DEFAULT_VALUE = true;
    public static final boolean ENABLE_BARNACLE_SPAWN_DEFAULT_VALUE = true;
    public static final int BARNACLE_SPAWN_WEIGHT_DEFAULT_VALUE = 4;
    public static final int BARNACLE_SPAWN_MIN_GROUP_SIZE_DEFAULT_VALUE = 1;
    public static final int BARNACLE_SPAWN_MAX_GROUP_SIZE_DEFAULT_VALUE = 1;
    public static final boolean ENABLE_PENGUIN_DEFAULT_VALUE = true;
    public static final boolean ENABLE_PENGUIN_SPAWN_DEFAULT_VALUE = true;
    public static final int PENGUIN_SPAWN_WEIGHT_DEFAULT_VALUE = 4;
    public static final int PENGUIN_SPAWN_MIN_GROUP_SIZE_DEFAULT_VALUE = 4;
    public static final int PENGUIN_SPAWN_MAX_GROUP_SIZE_DEFAULT_VALUE = 8;
    public static final float PENGUINS_GLIDE_STATUS_EFFECT_MODIFIER_DEFAULT_VALUE = 0.5F;
    public static final int PENGUIN_POTION_OF_GLIDING_DURATION_DEFAULT_VALUE = 180;
    public boolean enableBarnacle = ENABLE_BARNACLE_DEFAULT_VALUE;
    public boolean enableBarnacleSpawn = ENABLE_BARNACLE_SPAWN_DEFAULT_VALUE;
    public int barnacleSpawnWeight = BARNACLE_SPAWN_WEIGHT_DEFAULT_VALUE;
    public int barnacleSpawnMinGroupSize = BARNACLE_SPAWN_MIN_GROUP_SIZE_DEFAULT_VALUE;
    public int barnacleSpawnMaxGroupSize = BARNACLE_SPAWN_MAX_GROUP_SIZE_DEFAULT_VALUE;
    public boolean enablePenguin = ENABLE_PENGUIN_DEFAULT_VALUE;
    public boolean enablePenguinSpawn = ENABLE_PENGUIN_SPAWN_DEFAULT_VALUE;
    public int penguinSpawnWeight = PENGUIN_SPAWN_WEIGHT_DEFAULT_VALUE;
    public int penguinSpawnMinGroupSize = PENGUIN_SPAWN_MIN_GROUP_SIZE_DEFAULT_VALUE;
    public int penguinSpawnMaxGroupSize = PENGUIN_SPAWN_MAX_GROUP_SIZE_DEFAULT_VALUE;
    public float penguinsGlideStatusEffectModifier = PENGUINS_GLIDE_STATUS_EFFECT_MODIFIER_DEFAULT_VALUE;
    public int penguinPotionOfGlidingDuration = PENGUIN_POTION_OF_GLIDING_DURATION_DEFAULT_VALUE;

    public boolean enableCopperGolem = true;

    public boolean enableCrab = true;
    public boolean enableCrabSpawn = true;
    public int crabSpawnWeight = 14;
    public int crabSpawnMinGroupSize = 2;
    public int crabSpawnMaxGroupSize = 4;
    public int crabPotionOfReachingDuration = 3600;
    public int reachingStatusEffectModifier = 1;

    public boolean enableGlare = true;
    public boolean enableGlareSpawn = true;
    public boolean enableGlareGriefing = true;
    public int glareSpawnWeight = 4;
    public int glareSpawnMinGroupSize = 1;
    public int glareSpawnMaxGroupSize = 1;

    public boolean enableIceologer = true;
    public boolean enableIceologerSpawn = true;
    public boolean enableIceologerInRaids = true;
    public boolean fleeAwayFromIronGolems = true;
    public boolean generateIceologerCabinStructure = true;

    public boolean enableIllusioner = true;
    public boolean enableIllusionerSpawn = true;
    public boolean enableIllusionerInRaids = true;
    public boolean replaceVanillaIllusioner = true;
    public boolean generateIllusionerShackStructure = true;
    public int illusionerMaxIllusionsCount = 9;
    public int illusionerIllusionLifetimeTicks = 600;
    public int illusionerInvisibilityTicks = 60;

    public boolean enableMauler = true;
    public boolean enableMaulerSpawn = true;
    public boolean enableMaulerSpawnInDesert = true;
    public int maulerDesertSpawnWeight = 8;
    public int maulerDesertSpawnMinGroupSize = 1;
    public int maulerDesertSpawnMaxGroupSize = 1;
    public boolean enableMaulerSpawnInBadlands = true;
    public int maulerBadlandsSpawnWeight = 16;
    public int maulerBadlandsSpawnMinGroupSize = 1;
    public int maulerBadlandsSpawnMaxGroupSize = 1;
    public boolean enableMaulerSpawnInSavanna = true;
    public int maulerSavannaSpawnWeight = 32;
    public int maulerSavannaSpawnMinGroupSize = 1;
    public int maulerSavannaSpawnMaxGroupSize = 1;

    public boolean enableMoobloom = true;
    public boolean enableMoobloomSpawn = true;
    public int moobloomSpawnWeight = 4;
    public int moobloomSpawnMinGroupSize = 2;
    public int moobloomSpawnMaxGroupSize = 4;

    public boolean enableRascal = true;
    public boolean enableRascalSpawn = true;
    public int rascalSpawnWeight = 1;
    public int rascalSpawnMinGroupSize = 1;
    public int rascalSpawnMaxGroupSize = 1;
    public boolean rascalGiveRewardInBundle = true;

    public boolean enableTuffGolem = true;
    public boolean generateTuffGolemInStronghold = false;

    public boolean enableWildfire = true;
    public boolean generateCitadelStructure = true;

    public static void load() {
        FriendsAndFoesConfigSerializer.load();
    }

    public static void save() {
        FriendsAndFoesConfigSerializer.save();
    }
}