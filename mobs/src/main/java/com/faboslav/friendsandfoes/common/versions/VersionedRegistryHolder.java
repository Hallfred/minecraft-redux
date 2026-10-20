package com.faboslav.friendsandfoes.common.versions;

import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;


import com.teamresourceful.resourcefullib.common.registry.HolderRegistryEntry;
import net.minecraft.core.Holder;


public final class VersionedRegistryHolder
{
	
	public static <T> Holder<T> get(RegistryEntry<T> entry) {
		return ((HolderRegistryEntry<T>) entry).holder();
	}
	
}
