package com.haugen.redux.client.atmosphere;

import com.haugen.redux.MinecraftRedux;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.Camera;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class SkyHorizon {
    private static final Matrix4f INVERSE_SKY_VIEW = new Matrix4f();
    private static final Vector3f VIEW_UP = new Vector3f();
    private static final Vector3f SKY_COLOR = new Vector3f();
    private static final Vector3f FOG_COLOR = new Vector3f();
    private static ShaderInstance sky, celestial, stars;
    private static boolean drewSky, drewClouds;
    private static float terrainFogEnd;

    static void register() {
        CoreShaderRegistrationCallback.EVENT.register(context -> {
            context.register(MinecraftRedux.id("horizon_sky"), DefaultVertexFormat.POSITION, shader -> sky = shader);
            context.register(MinecraftRedux.id("horizon_celestial"), DefaultVertexFormat.POSITION_TEX, shader -> celestial = shader);
            context.register(MinecraftRedux.id("horizon_stars"), DefaultVertexFormat.POSITION, shader -> stars = shader);
        });
    }

    public static boolean applies(Camera camera) {
        var config = AtmosphereConfig.INSTANCE;
        var world = Minecraft.getInstance().level;
        var fluid = camera.getFluidInCamera();
        return config.enabled && config.fog && world != null && world.dimension().equals(Level.OVERWORLD)
                && (fluid == FogType.NONE || fluid == FogType.WATER);
    }

    public static ShaderInstance sky() { return sky; }

    public static void beginFrame() {
        drewSky = drewClouds = false;
        terrainFogEnd = 0;
    }

    public static boolean drawsClouds() { return drewClouds; }

    public static void captureBackdrop(Matrix4f view, Camera camera, float tick) {
        var client = Minecraft.getInstance();
        var world = client.level;
        var config = AtmosphereConfig.INSTANCE;
        var eye = camera.getPosition();
        boolean painted = !config.referenceMode && config.painterlySky;
        drewClouds = !config.referenceMode && config.painterlyClouds && client.options.getCloudsType() != CloudStatus.OFF;
        float angle = world.getTimeOfDay(tick) * Mth.TWO_PI;
        float sunHeight = Mth.cos(angle);
        float rain = world.getRainLevel(tick);
        float daylight = Mth.clamp((sunHeight + 0.13F) * 2.8F, 0, 1);
        float dusk = (1 - Mth.clamp(Math.abs(sunHeight - 0.03F) * 3.8F, 0, 1)) * (1 - rain);
        float drift = ((world.getGameTime() % 9830400L) + tick) * 0.02F;
        sky.safeGetUniform("SunAndWeather").set(-Mth.sin(angle), sunHeight, daylight, rain);
        sky.safeGetUniform("PaintedSky").set(painted ? dusk : -1);
        sky.safeGetUniform("CloudPass").set(0);
        sky.safeGetUniform("CloudOrigin").set((float) (eye.x % 98304), (float) (eye.z % 98304), (float) eye.y, drift);

        var inverse = INVERSE_SKY_VIEW.set(view).invert();
        VIEW_UP.set(inverse.m01(), inverse.m11(), inverse.m21()).normalize();
        float[] skyColor = RenderSystem.getShaderColor();
        float[] fogColor = RenderSystem.getShaderFogColor();
        SKY_COLOR.set(skyColor[0], skyColor[1], skyColor[2]);
        FOG_COLOR.set(fogColor[0], fogColor[1], fogColor[2]);
        drewSky = true;
    }

    public static void captureTerrainFog() {
        if (drewSky) terrainFogEnd = RenderSystem.getShaderFogEnd();
    }

    static boolean blendsTerrain() {
        return terrainFogEnd > 0;
    }

    static void applyTerrainBlend(EffectInstance effect) {
        effect.safeGetUniform("HorizonEnd").set(terrainFogEnd);
        if (!blendsTerrain()) return;
        effect.safeGetUniform("HorizonUp").set(VIEW_UP.x, VIEW_UP.y, VIEW_UP.z);
        effect.safeGetUniform("HorizonSky").set(SKY_COLOR.x, SKY_COLOR.y, SKY_COLOR.z);
        effect.safeGetUniform("HorizonFog").set(FOG_COLOR.x, FOG_COLOR.y, FOG_COLOR.z);
    }

    public static ShaderInstance celestial(Matrix4f view, Camera camera) {
        if (celestial != null) {
            var world = Minecraft.getInstance().level;
            float dip = 0;
            if (world != null && camera.getFluidInCamera() == FogType.NONE && world.canSeeSky(camera.getBlockPosition())) {
                float height = (float) (camera.getPosition().y - world.getSeaLevel());
                float t = Mth.clamp((height - 10F) / 95F, 0F, 1F);
                // A modest angular drop exposes open sky below eye level from high ground.
                dip = 0.20F * t * t * (3.0F - 2.0F * t);
            }
            celestial.safeGetUniform("HorizonDip").set(dip);
        }
        return horizon(celestial, view, camera);
    }

    public static ShaderInstance stars(Matrix4f view, Camera camera) {
        return horizon(stars, view, camera);
    }

    private static ShaderInstance horizon(ShaderInstance shader, Matrix4f view, Camera camera) {
        if (shader != null) {
            var inverse = INVERSE_SKY_VIEW.set(view).invert();
            shader.safeGetUniform("HorizonPlane").set(inverse.m01(), inverse.m11(), inverse.m21(), inverse.m31());
            float depth = camera.getFluidInCamera() == FogType.WATER
                    ? WaterClarity.deepFactor(WaterClarity.eyeDepth(Minecraft.getInstance().level, camera)) : 0.0F;
            shader.safeGetUniform("SkyTransmission").set(1.0F - 0.95F * depth);
        }
        return shader;
    }

    private SkyHorizon() {}
}
