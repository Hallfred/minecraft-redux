package com.haugen.redux.registry;

import com.haugen.redux.advancement.criterion.CompleteHideAndSeekGameCriterion;
import com.haugen.redux.content.mobs.FriendsAndFoes;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistries;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.TameAnimalTrigger;
import net.minecraft.core.registries.BuiltInRegistries;

public final class FriendsAndFoesCriterias {
    public static final ResourcefulRegistry<CriterionTrigger<?>> CRITERIAS = ResourcefulRegistries.create(BuiltInRegistries.TRIGGER_TYPES, FriendsAndFoes.MOD_ID);

    public static final RegistryEntry<TameAnimalTrigger> TAME_GLARE = CRITERIAS.register("tame_glare", TameAnimalTrigger::new);
    public static final RegistryEntry<CompleteHideAndSeekGameCriterion> COMPLETE_HIDE_AND_SEEK_GAME = CRITERIAS.register("complete_hide_and_seek_game", CompleteHideAndSeekGameCriterion::new);

    private FriendsAndFoesCriterias() {
    }
}
