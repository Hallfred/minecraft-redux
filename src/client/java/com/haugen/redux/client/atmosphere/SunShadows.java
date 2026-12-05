package com.haugen.redux.client.atmosphere;

import com.haugen.redux.client.mixin.LevelRendererInvoker;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class SunShadows {
    static final int SIZE = 1024;
    private static final boolean SODIUM = FabricLoader.getInstance().isModLoaded("sodium");
    private static final float EXTENT = 56;
    private final Matrix4f projection = new Matrix4f().setOrtho(-EXTENT, EXTENT, -EXTENT, EXTENT, 1, 201);
    private final Matrix4f lightView = new Matrix4f();
    private final Matrix4f viewToLight = new Matrix4f();
    private final Vector3f sun = new Vector3f();
    private final Vector3f viewSun = new Vector3f();
    private TextureTarget target;

    float daylight(WorldRenderContext context, float tick) {
        float angle = context.world().getTimeOfDay(tick) * Mth.TWO_PI;
        sun.set(-Mth.sin(angle), Mth.cos(angle), 0);
        context.positionMatrix().transformDirection(sun, viewSun).normalize();
        return Mth.clamp((sun.y - 0.06F) * 5, 0, 1) * (1 - context.world().getRainLevel(tick));
    }

    float shadowVisibility() {
        return (float) Mth.smoothstep(Mth.clamp((sun.y - 0.12F) / 0.23F, 0, 1));
    }

    void render(WorldRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        var camera = context.camera().getPosition();
        if (target == null) target = new TextureTarget(SIZE, SIZE, true, Minecraft.ON_OSX);
        // Snap the light-plane center in world space to keep the map stable as the camera moves.
        lightView.setLookAt(sun.x * 100, sun.y * 100, sun.z * 100, 0, 0, 0, 0, 0, 1);
        double planeX = lightView.m00() * camera.x + lightView.m10() * camera.y + lightView.m20() * camera.z;
        double planeY = lightView.m01() * camera.x + lightView.m11() * camera.y + lightView.m21() * camera.z;
        double texel = 2.0 * EXTENT / SIZE;
        lightView.m30((float) (planeX - Math.rint(planeX / texel) * texel));
        lightView.m31((float) (planeY - Math.rint(planeY / texel) * texel));
        context.positionMatrix().invert(viewToLight);
        lightView.mul(viewToLight, viewToLight);
        projection.mul(viewToLight, viewToLight);

        try {
            RenderSystem.depthMask(true);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            RenderSystem.enableDepthTest();
            RenderSystem.colorMask(false, false, false, false);
            // Two-sided depth keeps closed blocks casting toward the sun even when viewed from behind.
            RenderSystem.disableCull();
            var renderer = (LevelRendererInvoker) context.worldRenderer();
            renderer.redux$renderSectionLayer(RenderType.solid(), camera.x, camera.y, camera.z, lightView, projection);
            // Sodium submits both opaque and cutout geometry from its solid layer entry point.
            if (!SODIUM) {
                renderer.redux$renderSectionLayer(RenderType.cutoutMipped(), camera.x, camera.y, camera.z, lightView, projection);
                renderer.redux$renderSectionLayer(RenderType.cutout(), camera.x, camera.y, camera.z, lightView, projection);
            }
        } finally {
            RenderSystem.enableCull();
            RenderSystem.colorMask(true, true, true, true);
            client.getMainRenderTarget().bindWrite(true);
        }
    }

    Vector3f viewSun() { return viewSun; }
    Matrix4f viewToLight() { return viewToLight; }
    int texture() { return target == null ? 0 : target.getDepthTextureId(); }

    void close() {
        if (target != null) target.destroyBuffers();
        target = null;
    }
}
