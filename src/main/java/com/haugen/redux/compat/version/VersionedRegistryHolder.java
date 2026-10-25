package com.haugen.redux.compat.version;

import com.teamresourceful.resourcefullib.common.registry.HolderRegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import net.minecraft.core.Holder;


public final class VersionedRegistryHolder {

    public static <T> Holder<T> get(RegistryEntry<T> entry) {
        return ((HolderRegistryEntry<T>) entry).holder();
    }

}
