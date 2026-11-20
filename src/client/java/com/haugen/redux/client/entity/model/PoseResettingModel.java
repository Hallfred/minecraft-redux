package com.haugen.redux.client.entity.model;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;

public abstract class PoseResettingModel<T extends Entity> extends HierarchicalModel<T> {
    private ModelPart resetRoot;
    private ModelPart[] resetParts;

    protected final void resetPose() {
        ModelPart root = root();
        if (root != resetRoot) {
            resetParts = root.getAllParts().toArray(ModelPart[]::new);
            resetRoot = root;
        }
        for (ModelPart part : resetParts) part.resetPose();
    }
}
