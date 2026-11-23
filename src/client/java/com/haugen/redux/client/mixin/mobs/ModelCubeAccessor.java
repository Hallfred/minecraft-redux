package com.haugen.redux.client.mixin.mobs;

import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ModelPart.Cube.class)
public interface ModelCubeAccessor {
    @Accessor("polygons")
    ModelPart.Polygon[] redux$getPolygons();
}
