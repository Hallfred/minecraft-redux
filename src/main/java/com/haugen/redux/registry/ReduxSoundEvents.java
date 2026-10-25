package com.haugen.redux.registry;

import com.haugen.redux.MinecraftRedux;
import com.haugen.redux.content.mobs.FriendsAndFoes;
import com.haugen.redux.entity.BarnacleEntity;
import com.teamresourceful.resourcefullib.common.registry.HolderRegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistries;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

@SuppressWarnings("unused")
public class ReduxSoundEvents {

    public static final ResourcefulRegistry<SoundEvent> SOUND_EVENTS = ResourcefulRegistries.create(BuiltInRegistries.SOUND_EVENT, MinecraftRedux.MOD_ID);

    public static final RegistryEntry<SoundEvent> TORTOISE_AMBIENT = registerSoundEvent("entity.tortoise.ambient");
    public static final RegistryEntry<SoundEvent> TORTOISE_HIDE = registerSoundEvent("entity.tortoise.hide");
    public static final RegistryEntry<SoundEvent> TORTOISE_THUD = registerSoundEvent("entity.tortoise.thud");
    public static final RegistryEntry<SoundEvent> TORTOISE_HURT = registerSoundEvent("entity.tortoise.hurt");
    public static final RegistryEntry<SoundEvent> TORTOISE_DEATH = registerSoundEvent("entity.tortoise.death");
    public static final RegistryEntry<SoundEvent> TORTOISE_AMBIENT_BABY = registerSoundEvent("entity.tortoise.ambient_baby");
    public static final RegistryEntry<SoundEvent> TORTOISE_HURT_BABY = registerSoundEvent("entity.tortoise.hurt_baby");
    public static final RegistryEntry<SoundEvent> TORTOISE_DEATH_BABY = registerSoundEvent("entity.tortoise.death_baby");

    public static final RegistryEntry<SoundEvent> VULTURE_AMBIENT = registerSoundEvent("entity.vulture.ambient");
    public static final RegistryEntry<SoundEvent> VULTURE_HURT = registerSoundEvent("entity.vulture.hurt");
    public static final RegistryEntry<SoundEvent> VULTURE_DEATH = registerSoundEvent("entity.vulture.death");

    public static final RegistryEntry<SoundEvent> GATOR_EGG_BREAK = registerSoundEvent("entity.alligator.egg_break");
    public static final RegistryEntry<SoundEvent> GATOR_EGG_CRACK = registerSoundEvent("entity.alligator.egg_crack");
    public static final RegistryEntry<SoundEvent> GATOR_EGG_HATCH = registerSoundEvent("entity.alligator.egg_hatch");

    public static final RegistryEntry<SoundEvent> TORTOISE_EGG_BREAK = registerSoundEvent("entity.tortoise.egg_break");
    public static final RegistryEntry<SoundEvent> TORTOISE_EGG_CRACK = registerSoundEvent("entity.tortoise.egg_crack");
    public static final RegistryEntry<SoundEvent> TORTOISE_EGG_HATCH = registerSoundEvent("entity.tortoise.egg_hatch");

    public static final RegistryEntry<SoundEvent> GATOR_AMBIENT = registerSoundEvent("entity.alligator.ambient");
    public static final RegistryEntry<SoundEvent> GATOR_AMBIENT_BABY = registerSoundEvent("entity.alligator.ambient_baby");
    public static final RegistryEntry<SoundEvent> GATOR_HURT = registerSoundEvent("entity.alligator.hurt");
    public static final RegistryEntry<SoundEvent> GATOR_HURT_BABY = registerSoundEvent("entity.alligator.hurt_baby");
    public static final RegistryEntry<SoundEvent> GATOR_DEATH = registerSoundEvent("entity.alligator.death");
    public static final RegistryEntry<SoundEvent> GATOR_DEATH_BABY = registerSoundEvent("entity.alligator.death_baby");
    public static final RegistryEntry<SoundEvent> CATFISH_FLOP = registerSoundEvent("entity.catfish.flop");
    public static final RegistryEntry<SoundEvent> BASS_FLOP = registerSoundEvent("entity.bass.flop");

    public static final RegistryEntry<SoundEvent> LIZARD_AMBIENT = registerSoundEvent("entity.lizard.ambient");
    public static final RegistryEntry<SoundEvent> LIZARD_HURT = registerSoundEvent("entity.lizard.hurt");
    public static final RegistryEntry<SoundEvent> LIZARD_DEATH = registerSoundEvent("entity.lizard.death");

    public static final RegistryEntry<SoundEvent> ENTITY_BARNACLE_AMBIENT = registerSoundEvent("entity.barnacle.ambient", BarnacleEntity.AMBIENT_SOUND_RANGE);
    public static final RegistryEntry<SoundEvent> ENTITY_BARNACLE_ATTACK = registerSoundEvent("entity.barnacle.attack");
    public static final RegistryEntry<SoundEvent> ENTITY_BARNACLE_DEATH = registerSoundEvent("entity.barnacle.death");
    public static final RegistryEntry<SoundEvent> ENTITY_BARNACLE_HURT = registerSoundEvent("entity.barnacle.hurt");
    public static final RegistryEntry<SoundEvent> ENTITY_PENGUIN_AMBIENT = registerSoundEvent("entity.penguin.ambient");
    public static final RegistryEntry<SoundEvent> ENTITY_PENGUIN_DEATH = registerSoundEvent("entity.penguin.death");
    public static final RegistryEntry<SoundEvent> ENTITY_PENGUIN_HURT = registerSoundEvent("entity.penguin.hurt");
    public static final RegistryEntry<SoundEvent> ENTITY_PENGUIN_STEP = registerSoundEvent("entity.penguin.step");
    public static final RegistryEntry<SoundEvent> ENTITY_PENGUIN_WING_FLAP = registerSoundEvent("entity.penguin.wing_flap");
    public static final RegistryEntry<SoundEvent> ENTITY_PENGUIN_LAY_EGG = registerSoundEvent("entity.penguin.lay_egg");
    public static final RegistryEntry<SoundEvent> ENTITY_PENGUIN_EGG_CRACK = registerSoundEvent("entity.penguin.egg_crack");
    public static final RegistryEntry<SoundEvent> ENTITY_PENGUIN_EGG_HATCH = registerSoundEvent("entity.penguin.egg_hatch");

    public static final RegistryEntry<SoundEvent> ENTITY_COPPER_GOLEM_OXIDATION = registerSoundEvent("entity.copper_golem.oxidation");
    public static final RegistryEntry<SoundEvent> ENTITY_COPPER_GOLEM_SPAWN = registerSoundEvent("entity.copper_golem.spawn");
    public static final RegistryEntry<SoundEvent> ENTITY_COPPER_GOLEM_DEATH = registerSoundEvent("entity.copper_golem.death");
    public static final RegistryEntry<SoundEvent> ENTITY_COPPER_GOLEM_SPIN = registerSoundEvent("entity.copper_golem.spin");
    public static final RegistryEntry<SoundEvent> ENTITY_COPPER_GOLEM_HURT = registerSoundEvent("entity.copper_golem.hurt");
    public static final RegistryEntry<SoundEvent> ENTITY_COPPER_GOLEM_REPAIR = registerSoundEvent("entity.copper_golem.repair");
    public static final RegistryEntry<SoundEvent> ENTITY_COPPER_GOLEM_STEP = registerSoundEvent("entity.copper_golem.step");
    public static final RegistryEntry<SoundEvent> ENTITY_COPPER_GOLEM_WEATHERED_DEATH = registerSoundEvent("entity.copper_golem_weathered.death");
    public static final RegistryEntry<SoundEvent> ENTITY_COPPER_GOLEM_WEATHERED_SPIN = registerSoundEvent("entity.copper_golem_weathered.spin");
    public static final RegistryEntry<SoundEvent> ENTITY_COPPER_GOLEM_WEATHERED_HURT = registerSoundEvent("entity.copper_golem_weathered.hurt");
    public static final RegistryEntry<SoundEvent> ENTITY_COPPER_GOLEM_WEATHERED_STEP = registerSoundEvent("entity.copper_golem_weathered.step");
    public static final RegistryEntry<SoundEvent> ENTITY_COPPER_GOLEM_OXIDIZED_DEATH = registerSoundEvent("entity.copper_golem_oxidized.death");
    public static final RegistryEntry<SoundEvent> ENTITY_COPPER_GOLEM_OXIDIZED_SPIN = registerSoundEvent("entity.copper_golem_oxidized.spin");
    public static final RegistryEntry<SoundEvent> ENTITY_COPPER_GOLEM_OXIDIZED_HURT = registerSoundEvent("entity.copper_golem_oxidized.hurt");
    public static final RegistryEntry<SoundEvent> ENTITY_COPPER_GOLEM_OXIDIZED_STEP = registerSoundEvent("entity.copper_golem_oxidized.step");

    public static final RegistryEntry<SoundEvent> ENTITY_CRAB_DEATH = registerSoundEvent("entity.crab.death");
    public static final RegistryEntry<SoundEvent> ENTITY_CRAB_HURT = registerSoundEvent("entity.crab.hurt");
    public static final RegistryEntry<SoundEvent> ENTITY_CRAB_LAY_EGG = registerSoundEvent("entity.crab.lay_egg");
    public static final RegistryEntry<SoundEvent> ENTITY_CRAB_STEP = registerSoundEvent("entity.crab.step");
    public static final RegistryEntry<SoundEvent> ENTITY_CRAB_EGG_BREAK = registerSoundEvent("entity.crab.egg_break");
    public static final RegistryEntry<SoundEvent> ENTITY_CRAB_EGG_CRACK = registerSoundEvent("entity.crab.egg_crack");
    public static final RegistryEntry<SoundEvent> ENTITY_CRAB_EGG_HATCH = registerSoundEvent("entity.crab.egg_hatch");
    public static final RegistryEntry<SoundEvent> ENTITY_GLARE_AMBIENT = registerSoundEvent("entity.glare.ambient");
    public static final RegistryEntry<SoundEvent> ENTITY_GLARE_DEATH = registerSoundEvent("entity.glare.death");
    public static final RegistryEntry<SoundEvent> ENTITY_GLARE_EAT = registerSoundEvent("entity.glare.eat");
    public static final RegistryEntry<SoundEvent> ENTITY_GLARE_GRUMPINESS = registerSoundEvent("entity.glare.grumpiness");
    public static final RegistryEntry<SoundEvent> ENTITY_GLARE_GRUMPINESS_SHORT = registerSoundEvent("entity.glare.grumpiness_short");
    public static final RegistryEntry<SoundEvent> ENTITY_GLARE_HURT = registerSoundEvent("entity.glare.hurt");
    public static final RegistryEntry<SoundEvent> ENTITY_GLARE_RUSTLE = registerSoundEvent("entity.glare.rustle");
    public static final RegistryEntry<SoundEvent> ENTITY_GLARE_SHAKE = registerSoundEvent("entity.glare.shake");
    public static final RegistryEntry<SoundEvent> ENTITY_ICE_CHUNK_AMBIENT = registerSoundEvent("entity.ice_chunk.ambient");
    public static final RegistryEntry<SoundEvent> ENTITY_ICE_CHUNK_HIT = registerSoundEvent("entity.ice_chunk.hit");
    public static final RegistryEntry<SoundEvent> ENTITY_ICE_CHUNK_SUMMON = registerSoundEvent("entity.ice_chunk.summon");
    public static final RegistryEntry<SoundEvent> ENTITY_ICEOLOGER_AMBIENT = registerSoundEvent("entity.iceologer.ambient");
    public static final RegistryEntry<SoundEvent> ENTITY_ICEOLOGER_CAST_SPELL = registerSoundEvent("entity.iceologer.cast_spell");
    public static final RegistryEntry<SoundEvent> ENTITY_ICEOLOGER_DEATH = registerSoundEvent("entity.iceologer.death");
    public static final RegistryEntry<SoundEvent> ENTITY_ICEOLOGER_HURT = registerSoundEvent("entity.iceologer.hurt");
    public static final RegistryEntry<SoundEvent> ENTITY_ICEOLOGER_PREPARE_SLOWNESS = registerSoundEvent("entity.iceologer.prepare_slowness");
    public static final RegistryEntry<SoundEvent> ENTITY_ICEOLOGER_PREPARE_SUMMON = registerSoundEvent("entity.iceologer.prepare_summon");
    public static final RegistryEntry<SoundEvent> ENTITY_MAULER_BITE = registerSoundEvent("entity.mauler.bite");
    public static final RegistryEntry<SoundEvent> ENTITY_MAULER_DEATH = registerSoundEvent("entity.mauler.death");
    public static final RegistryEntry<SoundEvent> ENTITY_MAULER_GROWL = registerSoundEvent("entity.mauler.growl");
    public static final RegistryEntry<SoundEvent> ENTITY_MAULER_HURT = registerSoundEvent("entity.mauler.hurt");
    public static final RegistryEntry<SoundEvent> ENTITY_MOOBLOOM_CONVERT = registerSoundEvent("entity.moobloom.convert");
    public static final RegistryEntry<SoundEvent> ENTITY_MOOBLOOM_SHEAR = registerSoundEvent("entity.moobloom.shear");
    public static final RegistryEntry<SoundEvent> ENTITY_PLAYER_MIRROR_MOVE = registerSoundEvent("entity.player.mirror_move");
    public static final RegistryEntry<SoundEvent> ENTITY_RASCAL_AMBIENT = registerSoundEvent("entity.rascal.ambient");
    public static final RegistryEntry<SoundEvent> ENTITY_RASCAL_DISAPPEAR = registerSoundEvent("entity.rascal.disappear");
    public static final RegistryEntry<SoundEvent> ENTITY_RASCAL_HURT = registerSoundEvent("entity.rascal.hurt");
    public static final RegistryEntry<SoundEvent> ENTITY_RASCAL_NOD = registerSoundEvent("entity.rascal.nod");
    public static final RegistryEntry<SoundEvent> ENTITY_RASCAL_REAPPEAR = registerSoundEvent("entity.rascal.reappear");
    public static final RegistryEntry<SoundEvent> ENTITY_RASCAL_REWARD = registerSoundEvent("entity.rascal.reward");
    public static final RegistryEntry<SoundEvent> ENTITY_RASCAL_REWARD_BAD = registerSoundEvent("entity.rascal.reward_bad");
    public static final RegistryEntry<SoundEvent> ENTITY_TUFF_GOLEM_GLUE_ON = registerSoundEvent("entity.tuff_golem.glue_on");
    public static final RegistryEntry<SoundEvent> ENTITY_TUFF_GOLEM_GLUE_OFF = registerSoundEvent("entity.tuff_golem.glue_off");
    public static final RegistryEntry<SoundEvent> ENTITY_TUFF_GOLEM_HURT = registerSoundEvent("entity.tuff_golem.hurt");
    public static final RegistryEntry<SoundEvent> ENTITY_TUFF_GOLEM_MOVE = registerSoundEvent("entity.tuff_golem.move");
    public static final RegistryEntry<SoundEvent> ENTITY_TUFF_GOLEM_HOLD_ITEM = registerSoundEvent("entity.tuff_golem.hold_item");
    public static final RegistryEntry<SoundEvent> ENTITY_TUFF_GOLEM_DROP_ITEM = registerSoundEvent("entity.tuff_golem.drop_item");
    public static final RegistryEntry<SoundEvent> ENTITY_TUFF_GOLEM_REPAIR = registerSoundEvent("entity.tuff_golem.repair");
    public static final RegistryEntry<SoundEvent> ENTITY_TUFF_GOLEM_SLEEP = registerSoundEvent("entity.tuff_golem.sleep");
    public static final RegistryEntry<SoundEvent> ENTITY_TUFF_GOLEM_STEP = registerSoundEvent("entity.tuff_golem.step");
    public static final RegistryEntry<SoundEvent> ENTITY_TUFF_GOLEM_WAKE = registerSoundEvent("entity.tuff_golem.wake");
    public static final RegistryEntry<SoundEvent> ENTITY_WILDFIRE_SHIELD_DEBRIS_IMPACT = registerSoundEvent("entity.shield_debris.impact");
    public static final RegistryEntry<SoundEvent> ENTITY_WILDFIRE_AMBIENT = registerSoundEvent("entity.wildfire.ambient");
    public static final RegistryEntry<SoundEvent> ENTITY_WILDFIRE_DEATH = registerSoundEvent("entity.wildfire.death");
    public static final RegistryEntry<SoundEvent> ENTITY_WILDFIRE_HURT = registerSoundEvent("entity.wildfire.hurt");
    public static final RegistryEntry<SoundEvent> ENTITY_WILDFIRE_SHIELD_BREAK = registerSoundEvent("entity.wildfire.shield_break");
    public static final RegistryEntry<SoundEvent> ENTITY_WILDFIRE_SHOCKWAVE = registerSoundEvent("entity.wildfire.shockwave");
    public static final RegistryEntry<SoundEvent> ENTITY_WILDFIRE_SHOOT = registerSoundEvent("entity.wildfire.shoot");
    public static final RegistryEntry<SoundEvent> ENTITY_WILDFIRE_STEP = registerSoundEvent("entity.wildfire.step");
    public static final RegistryEntry<SoundEvent> ENTITY_WILDFIRE_SUMMON_BLAZE = registerSoundEvent("entity.wildfire.summon_blaze");
    public static final HolderRegistryEntry<SoundEvent> ITEM_EQUIP_WILDFIRE_CROWN = registerHolderSoundEvent("item.armor.equip_wildfire_crown");

    private ReduxSoundEvents() {
    }

    private static RegistryEntry<SoundEvent> registerSoundEvent(String path, float range) {
        return SOUND_EVENTS.register(path, () -> SoundEvent.createFixedRangeEvent(FriendsAndFoes.makeID(path), range));
    }

    private static RegistryEntry<SoundEvent> registerSoundEvent(String path) {
        return SOUND_EVENTS.register(path, () -> SoundEvent.createVariableRangeEvent(FriendsAndFoes.makeID(path)));
    }

    private static HolderRegistryEntry<SoundEvent> registerHolderSoundEvent(String path) {
        return SOUND_EVENTS.registerHolder(path, () -> SoundEvent.createVariableRangeEvent(FriendsAndFoes.makeID(path)));
    }
}
