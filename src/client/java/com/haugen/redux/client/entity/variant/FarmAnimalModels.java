package com.haugen.redux.client.entity.variant;

import com.haugen.redux.client.mixin.mobs.LayerDefinitionAccessor;
import com.haugen.redux.content.drop.FarmAnimalVariant;
import net.minecraft.client.model.ChickenModel;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.model.PigModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

final class FarmAnimalModels {
    private FarmAnimalModels() {
    }

    static ModelPart cow(FarmAnimalVariant variant) {
        MeshDefinition mesh = mesh(CowModel.createBodyLayer());
        PartDefinition root = mesh.getRoot();
        boolean cold = variant == FarmAnimalVariant.COLD;
        CubeListBuilder head = CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4, -4, -6, 8, 8, 6)
                .texOffs(cold ? 9 : 1, 33).addBox(-3, 1, -7, 6, 3, 1);
        if (!cold) {
            head.texOffs(27, 0).addBox(-8, -3, -5, 4, 2, 2)
                    .texOffs(39, 0).addBox(-8, -5, -5, 2, 2, 2)
                    .texOffs(27, 0).mirror().addBox(4, -3, -5, 4, 2, 2)
                    .texOffs(39, 0).addBox(6, -5, -5, 2, 2, 2);
        }
        PartDefinition headPart = root.addOrReplaceChild("head", head, PartPose.offset(0, 4, -8));
        if (cold) {
            headPart.addOrReplaceChild("right_horn", CubeListBuilder.create().texOffs(0, 40)
                    .addBox(-1.5F, -4.5F, -0.5F, 2, 6, 2),
                    PartPose.offsetAndRotation(-4.5F, -2.5F, -3.5F, Mth.HALF_PI, 0, 0));
            headPart.addOrReplaceChild("left_horn", CubeListBuilder.create().texOffs(0, 32)
                    .addBox(-1.5F, -3, -0.5F, 2, 6, 2),
                    PartPose.offsetAndRotation(5.5F, -2.5F, -5, Mth.HALF_PI, 0, 0));
            root.addOrReplaceChild("body", CubeListBuilder.create()
                    .texOffs(18, 4).addBox(-6, -10, -7, 12, 18, 10)
                    .texOffs(52, 0).addBox(-2, 2, -8, 4, 6, 1)
                    .texOffs(20, 32).addBox(-6, -10, -7, 12, 18, 10, new CubeDeformation(0.5F)),
                    PartPose.offsetAndRotation(0, 5, 2, Mth.HALF_PI, 0, 0));
        }
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    static ModelPart coldPig() {
        MeshDefinition mesh = mesh(PigModel.createBodyLayer(CubeDeformation.NONE));
        mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(28, 8).addBox(-5, -10, -7, 10, 16, 8)
                .texOffs(28, 32).addBox(-5, -10, -7, 10, 16, 8, new CubeDeformation(0.4F)),
                PartPose.offsetAndRotation(0, 11, 2, Mth.HALF_PI, 0, 0));
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    static ModelPart chicken(boolean cluckshroom) {
        MeshDefinition mesh = mesh(ChickenModel.createBodyLayer());
        PartDefinition root = mesh.getRoot();
        if (cluckshroom) {
            PartDefinition head = root.getChild("head");
            head.addOrReplaceChild("mushroom", CubeListBuilder.create().texOffs(2, 25)
                    .addBox(-2.5F, -4, 0, 5, 5, 0),
                    PartPose.offsetAndRotation(0, -6, -0.5F, 0, Mth.PI / 4, 0));
            head.addOrReplaceChild("mushroom_cross", CubeListBuilder.create().texOffs(14, 25)
                    .addBox(-2.5F, -4, 0, 5, 5, 0),
                    PartPose.offsetAndRotation(0, -6, -0.5F, 0, -Mth.PI / 4, 0));
        } else {
            root.addOrReplaceChild("head", CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-2, -6, -2, 4, 6, 3)
                    .texOffs(44, 0).addBox(-3, -7, -2.015F, 6, 3, 4),
                    PartPose.offset(0, 15, -4));
            root.addOrReplaceChild("body", CubeListBuilder.create()
                    .texOffs(0, 9).addBox(-3, -4, -3, 6, 8, 6)
                    .texOffs(38, 9).addBox(0, 3, -1, 0, 3, 5),
                    PartPose.offsetAndRotation(0, 16, 0, Mth.HALF_PI, 0, 0));
        }
        return mesh.getRoot().bake(64, 32);
    }

    private static MeshDefinition mesh(LayerDefinition layer) {
        return ((LayerDefinitionAccessor) layer).redux$getMesh();
    }

}
