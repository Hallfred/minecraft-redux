package com.haugen.redux.client.entity.animation.animator;

import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

public final class ModelPartAnimator {
    public static void setXPosition(ModelPart modelPart, float x) {
        modelPart.x = x;
    }

    public static void setYPosition(ModelPart modelPart, float y) {
        modelPart.y = y;
    }

    public static void setPosition(
            ModelPart modelPart,
            Vector3f position
    ) {
        modelPart.setPos(position.x(), position.y(), position.z());
    }

    public static void setYRotation(ModelPart modelPart, float y) {
        modelPart.yRot = y;
    }

    public static void setRotation(
            ModelPart modelPart,
            Vector3f rotation
    ) {
        modelPart.setRotation(rotation.x(), rotation.y(), rotation.z());
    }
}
