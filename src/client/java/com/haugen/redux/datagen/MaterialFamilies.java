package com.haugen.redux.datagen;

import com.haugen.redux.content.stone.StoneSet;
import com.haugen.redux.content.wood.WoodSet;
import net.minecraft.data.BlockFamily;

/**
 * Adapt common content definitions to vanilla's model and recipe family generators.
 */
final class MaterialFamilies {
    private MaterialFamilies() {
    }

    static BlockFamily wood(WoodSet set) {
        var builder = new BlockFamily.Builder(set.planks()).recipeGroupPrefix("wooden");
        set.shapes().forEach((shape, block) -> {});
        return builder.getFamily();
    }

    static BlockFamily stone(StoneSet set) {
        return new BlockFamily.Builder(set.base()).stairs(set.stairs()).slab(set.slab()).wall(set.wall()).getFamily();
    }
}
