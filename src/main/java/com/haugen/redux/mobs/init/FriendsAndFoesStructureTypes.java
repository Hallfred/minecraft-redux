package com.haugen.redux.mobs.init;

import com.haugen.redux.mobs.FriendsAndFoes;
import com.haugen.redux.mobs.world.structures.CitadelStructure;
import com.haugen.redux.mobs.world.structures.IceologerCabinStructure;
import com.haugen.redux.mobs.world.structures.IllusionerShackStructure;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistries;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
import com.haugen.redux.mobs.world.structures.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.StructureType;

public final class FriendsAndFoesStructureTypes
{
	public static final ResourcefulRegistry<StructureType<?>> STRUCTURE_TYPES = ResourcefulRegistries.create(BuiltInRegistries.STRUCTURE_TYPE, FriendsAndFoes.MOD_ID);

	public static final RegistryEntry<StructureType<CitadelStructure>> CITADEL_STRUCTURE = STRUCTURE_TYPES.register("citadel_structure", () -> () -> CitadelStructure.CODEC);
	public static final RegistryEntry<StructureType<IceologerCabinStructure>> ICEOLOGER_CABIN_STRUCTURE = STRUCTURE_TYPES.register("iceologer_cabin_structure", () -> () -> IceologerCabinStructure.CODEC);
	public static final RegistryEntry<StructureType<IllusionerShackStructure>> ILLUSIONER_SHACK_STRUCTURE = STRUCTURE_TYPES.register("illusioner_shack_structure", () -> () -> IllusionerShackStructure.CODEC);

	private FriendsAndFoesStructureTypes() {
	}
}
