package com.haugen.redux.client.entity.renderer;

import net.minecraft.client.model.SquidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.animal.Squid;

/**
 * Converted from the supplied squid.jem; Minecraft 1.21.1 Mojang mappings.
 */
public final class ReduxSquidModel<T extends Squid> extends SquidModel<T> {
    public ReduxSquidModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Preserve vanilla animation parents. JEM geometry is attached beneath them.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("body_geometry", CubeListBuilder.create()
                        .texOffs(0, 27).addBox(-3.0F, 3.0F, -3.0F, 6.0F, 5.0F, 6.0F)
                        .texOffs(0, 0).addBox(0.0F, -8.55F, -7.5F, 0.0F, 12.0F, 15.0F)
                        .texOffs(30, 0).addBox(-4.0F, -6.5F, -4.0F, 8.0F, 10.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.57079633F, 0.0F));

        PartDefinition tentacle0 = root.addOrReplaceChild("tentacle0", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.0F, 15.0F, 0.0F, 0.0F, 1.57079633F, 0.0F));
        tentacle0.addOrReplaceChild("tentacle0_geometry", CubeListBuilder.create()
                        .texOffs(0, 43).addBox(-5.5F, 4.0F, -3.2F, 1.5F, 10.0F, 1.0F)
                        .texOffs(24, 27).addBox(-5.5F, 1.0F, -4.6F, 1.5F, 15.0F, 1.0F)
                        .texOffs(12, 54).addBox(-6.0F, 16.0F, -4.6F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(5.0F, -7.0F, 0.0F, 0.0F, 0.0F, 0.0F));

        PartDefinition tentacle1 = root.addOrReplaceChild("tentacle1", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.53553391F, 15.0F, 3.53553391F, 0.0F, 0.78539816F, 0.0F));
        tentacle1.addOrReplaceChild("tentacle1_geometry", CubeListBuilder.create()
                        .texOffs(0, 43).addBox(-1.5F, 4.0F, 0.35F, 1.5F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(1.0F, -7.0F, -3.5F, 0.0F, 0.0F, 0.0F));

        PartDefinition tentacle2 = root.addOrReplaceChild("tentacle2", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 15.0F, 5.0F, 0.0F, 0.0F, 0.0F));
        tentacle2.addOrReplaceChild("tentacle2_geometry", CubeListBuilder.create()
                        .texOffs(0, 43).addBox(-0.75F, 4.0F, 1.8F, 1.5F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -7.0F, -5.0F, 0.0F, 0.0F, 0.0F));

        PartDefinition tentacle3 = root.addOrReplaceChild("tentacle3", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.53553391F, 15.0F, 3.53553391F, 0.0F, -0.78539816F, 0.0F));
        tentacle3.addOrReplaceChild("tentacle3_geometry", CubeListBuilder.create()
                        .texOffs(0, 43).addBox(0.5F, 4.0F, 0.35F, 1.5F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(-1.0F, -7.0F, -3.1F, 0.0F, 0.0F, 0.0F));

        PartDefinition tentacle4 = root.addOrReplaceChild("tentacle4", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.0F, 15.0F, 0.0F, 0.0F, -1.57079633F, 0.0F));
        tentacle4.addOrReplaceChild("tentacle4_geometry", CubeListBuilder.create()
                        .texOffs(0, 43).addBox(-0.5F, 4.0F, -3.2F, 1.5F, 10.0F, 1.0F)
                        .texOffs(24, 27).addBox(-0.5F, 1.0F, -4.6F, 1.5F, 15.0F, 1.0F)
                        .texOffs(12, 54).addBox(-1.0F, 16.0F, -4.6F, 2.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -7.0F, 0.0F, 0.0F, 0.0F, 0.0F));

        PartDefinition tentacle5 = root.addOrReplaceChild("tentacle5", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.53553391F, 15.0F, -3.53553391F, 0.0F, -2.35619449F, 0.0F));
        tentacle5.addOrReplaceChild("tentacle5_geometry", CubeListBuilder.create()
                        .texOffs(0, 43).addBox(-4.25F, 4.0F, -6.65F, 1.5F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(3.95F, -7.0F, 4.0F, 0.0F, 0.0F, 0.0F));

        PartDefinition tentacle6 = root.addOrReplaceChild("tentacle6", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 15.0F, -5.0F, 0.0F, -3.14159265F, 0.0F));
        tentacle6.addOrReplaceChild("tentacle6_geometry", CubeListBuilder.create()
                        .texOffs(0, 43).addBox(-0.5F, 4.0F, -8.2F, 1.5F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -7.0F, 5.0F, 0.0F, 0.0F, 0.0F));

        PartDefinition tentacle7 = root.addOrReplaceChild("tentacle7", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.53553391F, 15.0F, -3.53553391F, 0.0F, -3.92699082F, 0.0F));
        tentacle7.addOrReplaceChild("tentacle7_geometry", CubeListBuilder.create()
                        .texOffs(0, 43).addBox(-1.49F, 4.0F, -7.0F, 1.5F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(0.75F, -7.0F, 4.0F, 0.0F, 0.0F, 0.0F));

        return LayerDefinition.create(mesh, 80, 80);
    }
}
