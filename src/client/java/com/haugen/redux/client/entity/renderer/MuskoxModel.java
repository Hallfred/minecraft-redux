package com.haugen.redux.client.entity.renderer;

import com.haugen.redux.client.mixin.mobs.ModelCubeAccessor;
import com.haugen.redux.entity.Muskox;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import static net.minecraft.core.Direction.*;

final class MuskoxModel extends CowModel<Muskox> {
    MuskoxModel() {
        super(createRoot());
    }

    private static ModelPart createRoot() {
        int size = 96;
        ModelPart body = part(PartPose.offsetAndRotation(0, 4, 2, Mth.HALF_PI, 0, 0), List.of(
                box(size, -6, -9, -9, 12, 18, 10,
                        face(NORTH, 80, 32, 92, 50),
                        face(EAST, 70, 32, 80, 50),
                        face(WEST, 48, 32, 58, 50),
                        face(UP, 70, 32, 58, 22),
                        face(DOWN, 70, 50, 58, 60)),
                box(size, -6.5F, -9.5F, -13, 13, 19, 14,
                        face(EAST, 34, 32, 48, 51),
                        face(SOUTH, 19, 32, 32, 51),
                        face(WEST, 3, 32, 17, 51),
                        face(UP, 32, 30, 19, 19),
                        face(DOWN, 32, 51, 19, 65)),
                box(size, -6.5F, -9.5F, 1, 13, 10, 2,
                        face(NORTH, 4, 32, 17, 42),
                        face(EAST, 32, 32, 34, 42),
                        face(SOUTH, 19, 32, 32, 42),
                        face(WEST, 17, 32, 19, 42),
                        face(UP, 32, 32, 19, 30),
                        face(DOWN, 32, 30, 19, 32)),
                adultBox(-2, 3, -11, 4, 6, 1, 71, 11, false)));
        ModelPart face = part(PartPose.offsetAndRotation(0, -17.91276F, -7.9981F, -Mth.PI / 6, 0, 0), List.of(
                box(size, -3, -5, -6, 6, 9, 7,
                        face(NORTH, 42, 69, 48, 78),
                        face(EAST, 35, 69, 42, 78),
                        face(SOUTH, 55, 69, 61, 78),
                        face(WEST, 48, 69, 55, 78),
                        face(UP, 48, 69, 42, 62),
                        face(DOWN, 48, 87, 42, 80)),
                box(size, -2, 6, -6, 4, 1, 4,
                        face(NORTH, 36, 6, 40, 7),
                        face(EAST, 32, 9, 36, 10),
                        face(SOUTH, 36, 5, 40, 6),
                        face(WEST, 40, 9, 44, 10),
                        face(UP, 41, 5, 35, 4),
                        face(DOWN, 40, 11, 36, 7)),
                box(size, -3, 4, -6, 6, 2, 6,
                        face(NORTH, 42, 78, 48, 80),
                        face(EAST, 36, 78, 42, 80),
                        face(SOUTH, 42, 86, 48, 88),
                        face(WEST, 48, 78, 54, 80),
                        face(DOWN, 48, 86, 42, 80)),
                box(size, -4, -4, -4, 8, 3, -3,
                        face(NORTH, 55, 69, 61, 72),
                        face(EAST, 38, 15, 35, 18),
                        face(SOUTH, 39, 11, 47, 14),
                        face(WEST, 51, 15, 48, 18),
                        face(UP, 47, 18, 39, 15),
                        face(DOWN, 39, 15, 47, 18)),
                box(size, -6, -4, -4, 12, 3, 1,
                        face(NORTH, 53, 4, 65, 7),
                        face(EAST, 52, 7, 53, 10),
                        face(SOUTH, 53, 10, 65, 13),
                        face(WEST, 65, 7, 66, 10),
                        face(UP, 65, 11, 53, 10),
                        face(DOWN, 65, 10, 53, 11))));
        ModelPart muzzle = part(PartPose.offsetAndRotation(0, -20.91276F, -8.9981F, 2.5F * Mth.DEG_TO_RAD, 0, 0), List.of(
                box(size, 0, 4, -4, 0, 8, 6,
                        face(EAST, 56, 80, 62, 88))));
        ModelPart headAttachment = part(PartPose.offsetAndRotation(0, 20, 7, -2.5F * Mth.DEG_TO_RAD, 0, 0), List.of(), Map.of("face", face, "muzzle", muzzle));
        ModelPart head = part(PartPose.offset(0, 4, -8), List.of(), Map.of("face_attachment", headAttachment));
        return root(head, body,
                adultLeg(-4, 8, true), adultLeg(4, 8, false),
                adultLeg(-4, -5, true), adultLeg(4, -5, false));
    }

    private static ModelPart adultLeg(float x, float z, boolean mirror) {
        return part(PartPose.offset(x, 12, z), List.of(adultBox(-2, 0, -2, 4, 12, 4, 6, 63, mirror)));
    }

    private static ModelPart root(ModelPart head, ModelPart body, ModelPart rightHind, ModelPart leftHind,
                                  ModelPart rightFront, ModelPart leftFront) {
        return new ModelPart(List.of(), Map.of("head", head, "body", body,
                "right_hind_leg", rightHind, "left_hind_leg", leftHind,
                "right_front_leg", rightFront, "left_front_leg", leftFront));
    }

    private static ModelPart part(PartPose pose, List<ModelPart.Cube> cubes) {
        return part(pose, cubes, Map.of());
    }

    private static ModelPart part(PartPose pose, List<ModelPart.Cube> cubes, Map<String, ModelPart> children) {
        ModelPart part = new ModelPart(cubes, children);
        part.setInitialPose(pose);
        part.loadPose(pose);
        return part;
    }

    private static ModelPart.Cube adultBox(float x, float y, float z, float width, float height, float depth,
                                           int u, int v, boolean mirror) {
        return new ModelPart.Cube(u, v, x, y, z, width, height, depth, 0, 0, 0, mirror, 96, 96, EnumSet.allOf(Direction.class));
    }

    // The exported model uses per-face UVs, including mirrored rectangles.
    private static ModelPart.Cube box(int size, float x, float y, float z, float width, float height, float depth,
                                     Face... faces) {
        var byDirection = new EnumMap<Direction, Face>(Direction.class);
        for (Face face : faces) byDirection.put(face.direction(), face);
        return new FaceMappedCube(size, x, y, z, width, height, depth, byDirection);
    }

    private static final class FaceMappedCube extends ModelPart.Cube {
        private final ModelPart.Polygon[] faces;

        FaceMappedCube(int size, float x, float y, float z, float width, float height, float depth, Map<Direction, Face> uvs) {
            super(0, 0, x, y, z, width, height, depth, 0, 0, 0, false, size, size, uvs.keySet());
            var template = ((ModelCubeAccessor) (ModelPart.Cube) this).redux$getPolygons();
            faces = new ModelPart.Polygon[template.length];
            for (int i = 0; i < template.length; i++) {
                var polygon = template[i];
                Direction direction = Direction.getNearest(polygon.normal.x, polygon.normal.y, polygon.normal.z);
                Face uv = uvs.get(direction);
                faces[i] = new ModelPart.Polygon(polygon.vertices.clone(), uv.u1(), uv.v1(), uv.u2(), uv.v2(),
                        size, size, false, direction);
            }
        }

        // Sodium caches box UVs at construction. Submit the exported face UVs directly.
        @Override
        public void compile(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color) {
            var normal = new Vector3f();
            var position = new Vector3f();
            for (var face : faces) {
                pose.transformNormal(face.normal, normal);
                for (var vertex : face.vertices) {
                    pose.pose().transformPosition(vertex.pos.x / 16, vertex.pos.y / 16, vertex.pos.z / 16, position);
                    buffer.addVertex(position.x, position.y, position.z, color, vertex.u, vertex.v,
                            overlay, light, normal.x, normal.y, normal.z);
                }
            }
        }
    }

    private static Face face(Direction direction, float u1, float v1, float u2, float v2) {
        return new Face(direction, u1, v1, u2, v2);
    }

    private record Face(Direction direction, float u1, float v1, float u2, float v2) {
    }
}
