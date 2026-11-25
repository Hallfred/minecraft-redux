package com.haugen.redux.content.dye;

import net.minecraft.world.entity.animal.Sheep;
import org.jetbrains.annotations.Nullable;

public interface SheepWoolDye {
    String redux$woolDye();

    @Nullable
    static DyeContent.ColorSet get(Sheep sheep) {
        return DyeContent.byName(((SheepWoolDye) sheep).redux$woolDye());
    }
}
