package com.haugen.redux.client.atmosphere;

import com.haugen.redux.MinecraftRedux;
import com.mojang.blaze3d.pipeline.MainTarget;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.lwjgl.opengl.ARBTextureBarrier;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL45;

/** World-only presentation; never replaces spectator post effects or processes the HUD/hand. */
public final class AtmosphereRendering {
    private static final SunShadows SUN = new SunShadows();
    private static final WaterSurfaceFog WATER = new WaterSurfaceFog();
    private static final long GRAIN_EPOCH = System.nanoTime();
    private static final Matrix4f INVERSE_PROJECTION = new Matrix4f();
    private static RenderTarget compositeOutput, sceneTarget;
    private static TextureTarget glowTarget;
    private static PostPass composite, extractGlow;
    private static int width, height, sceneTexture;
    private static boolean failed;
    private static float skyExposure = Float.NaN;

    public static void register() {
        SkyHorizon.register();
        WaterSurfaceFog.register();
        WorldRenderEvents.LAST.register(context -> {
            var config = AtmosphereConfig.INSTANCE;
            if (!config.enabled) return;
            WATER.render(context);
            if (SkyHorizon.blendsTerrain() || (!config.referenceMode && (config.imageTreatment() || (config.lighting && config.stylizedLighting)))) {
                renderPresentation(context, config);
            }
        });
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override public ResourceLocation getFabricId() { return MinecraftRedux.id("atmosphere"); }
            @Override public void onResourceManagerReload(ResourceManager manager) {
                AtmosphereConfig.reload();
                BiomeAtmosphere.reload(manager);
                resetOnRenderThread();
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> resetOnRenderThread());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> resetOnRenderThread());
    }

    public static void invalidateWaterColumn(ClientLevel level, int x, int z) {
        WATER.invalidateColumn(level, x, z);
    }

    public static void invalidateWaterChunk(ClientLevel level, int x, int z) {
        WATER.invalidateChunk(level, x, z);
    }

    private static void renderPresentation(WorldRenderContext context, AtmosphereConfig config) {
        if (failed) return;
        var client = Minecraft.getInstance();
        var main = client.getMainRenderTarget();
        if (main.viewWidth < 4 || main.viewHeight < 4) return;
        try {
            if (composite == null || sceneTarget != main || sceneTexture != main.getColorTextureId()
                    || width != main.viewWidth || height != main.viewHeight) {
                close();
                sceneTarget = main;
                sceneTexture = main.getColorTextureId();
                width = main.viewWidth;
                height = main.viewHeight;
                compositeOutput = compositeTarget(main, client);
                // The 1.21.1 effect loader resolves program paths under minecraft:.
                composite = new PostPass(programs(client), "redux/color_grade", main, compositeOutput, false);
                composite.setOrthoMatrix(new Matrix4f());
                composite.addAuxAsset("DepthSampler", main::getDepthTextureId, width, height);
                composite.addAuxAsset("SunDepth", SUN::texture, SunShadows.SIZE, SunShadows.SIZE);
                composite.addAuxAsset("GlowSampler", () -> glowTarget == null ? 0 : glowTarget.getColorTextureId(),
                        Math.max(1, width / 4), Math.max(1, height / 4));
            }

            var effect = composite.getEffect();
            SkyHorizon.applyTerrainBlend(effect);
            boolean horizon = SkyHorizon.blendsTerrain();
            boolean atmosphere = !config.referenceMode && config.atmosphericPerspective && horizon
                    && context.camera().getFluidInCamera() == FogType.NONE;
            float tick = context.tickCounter().getGameTimeDeltaPartialTick(false);
            boolean lighting = config.lighting && config.stylizedLighting && !config.referenceMode && naturalLighting(context, client, tick);
            float exposure = atmosphere || lighting ? skyExposure(context) : 0;
            float daylight = lighting ? SUN.daylight(context, tick) * exposure : 0;
            float direct = config.coloredLighting ? daylight * config.sunlightStrength : 0;
            float shadow = daylight * SUN.shadowVisibility() * config.sunShadowStrength;
            float glow = lighting ? config.firelightBloom : 0;
            if (horizon || direct > 0 || shadow > 0.001F) {
                effect.safeGetUniform("InverseProjection").set(INVERSE_PROJECTION.set(context.projectionMatrix()).invert());
            }
            if (shadow > 0.001F) {
                SUN.render(context);
                effect.safeGetUniform("ViewToSun").set(SUN.viewToLight());
            }
            var sun = SUN.viewSun();
            effect.safeGetUniform("SunDirection").set(sun.x, sun.y, sun.z);
            effect.safeGetUniform("DirectStrength").set(direct);
            effect.safeGetUniform("ShadowStrength").set(shadow > 0.001F ? shadow : 0);
            effect.safeGetUniform("GlowStrength").set(glow);
            effect.safeGetUniform("AirDensity").set(atmosphere ? config.airDensity
                    * (1 + context.world().getRainLevel(tick) * (config.rainDensityMultiplier - 1))
                    * exposure * BiomeAtmosphere.density() : 0);
            effect.safeGetUniform("HazeStart").set(config.hazeStart);
            effect.safeGetUniform("GroundFogScale").set(config.groundFogScale);
            effect.safeGetUniform("EyeHeightAboveSea").set((float) (context.camera().getPosition().y - context.world().getSeaLevel()));
            effect.safeGetUniform("DistantDesaturation").set(config.distantDesaturation);

            boolean grade = !config.referenceMode && config.colorGrading;
            effect.safeGetUniform("Shoulder").set(!config.referenceMode && config.toneMapping ? config.highlightCompression : 0);
            effect.safeGetUniform("Saturation").set(grade ? config.saturation : 1);
            effect.safeGetUniform("Contrast").set(grade ? config.gradeContrast : 1);
            effect.safeGetUniform("BlackLift").set(grade ? config.blackLift : 0);
            effect.safeGetUniform("SplitTone").set(!config.referenceMode && config.splitToning ? config.splitToneStrength : 0);
            effect.safeGetUniform("GrainStrength").set(!config.referenceMode && config.filmGrain ? config.grainStrength : 0);
            effect.safeGetUniform("GrainSize").set(Math.max(1F, config.grainSize * height / 1080F));
            // Wrap at a whole number of grain frames. Zero Hz freezes the pattern.
            effect.safeGetUniform("GrainFrame").set((float) (((System.nanoTime() - GRAIN_EPOCH) * 1.0e-9 * config.grainRefreshHz) % 256.0));

            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            if (glow > 0) {
                if (extractGlow == null) {
                    glowTarget = new TextureTarget(Math.max(1, width / 4), Math.max(1, height / 4), false, Minecraft.ON_OSX);
                    glowTarget.setFilterMode(GL11.GL_LINEAR);
                    extractGlow = new PostPass(programs(client), "redux/firelight", main, glowTarget, false);
                    extractGlow.setOrthoMatrix(new Matrix4f());
                    extractGlow.addAuxAsset("DepthSampler", main::getDepthTextureId, width, height);
                }
                extractGlow.process(0);
            }
            if (compositeOutput instanceof SceneColorAttachment) {
                // Each fragment reads only its own texel. Depth is detached from the draw FBO.
                if (GL.getCapabilities().OpenGL45) GL45.glTextureBarrier();
                else ARBTextureBarrier.glTextureBarrier();
                RenderSystem.colorMask(true, true, true, false);
                try {
                    composite.process(0);
                } finally {
                    RenderSystem.colorMask(true, true, true, true);
                }
            } else {
                composite.process(0);
                main.bindWrite(true);
                compositeOutput.blitToScreen(width, height);
            }
        } catch (IOException | RuntimeException exception) {
            close();
            failed = true;
            MinecraftRedux.LOGGER.error("Could not render atmosphere post processing", exception);
        } finally {
            main.bindWrite(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
        }
    }

    private static boolean naturalLighting(WorldRenderContext context, Minecraft client, float tick) {
        if (!context.world().dimension().equals(Level.OVERWORLD) || context.camera().getFluidInCamera() != FogType.NONE
                || context.world().getSkyFlashTime() > 0 || client.gameRenderer.getDarkenWorldAmount(tick) > 0) return false;
        return !(context.camera().getEntity() instanceof LivingEntity living
                && (living.hasEffect(MobEffects.NIGHT_VISION) || living.hasEffect(MobEffects.DARKNESS)
                    || living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.CONDUIT_POWER)));
    }

    private static float skyExposure(WorldRenderContext context) {
        var eye = BlockPos.containing(context.camera().getPosition());
        float sky = context.world().getBrightness(LightLayer.SKY, eye) / 15.0F;
        float target = sky * sky * (3 - 2 * sky);
        // Fade across skylight steps so entering a cave does not abruptly remove outdoor haze.
        float blend = (float) -Math.expm1(-0.30F * context.tickCounter().getRealtimeDeltaTicks());
        skyExposure = Float.isNaN(skyExposure) ? target : skyExposure + (target - skyExposure) * blend;
        return skyExposure;
    }

    private static ResourceProvider programs(Minecraft client) {
        return id -> client.getResourceManager().getResource(
                id.getNamespace().equals("minecraft") && id.getPath().startsWith("shaders/program/redux/")
                        ? MinecraftRedux.id(id.getPath()) : id);
    }

    private static RenderTarget compositeTarget(RenderTarget main, Minecraft client) {
        var capabilities = GL.getCapabilities();
        if ((capabilities.OpenGL45 || capabilities.GL_ARB_texture_barrier)
                && main instanceof MainTarget
                && main.width == main.viewWidth && main.height == main.viewHeight
                && bundledShaders(client)) {
            var attachment = new SceneColorAttachment(main);
            try {
                attachment.checkStatus();
                return attachment;
            } catch (RuntimeException failure) {
                attachment.destroyBuffers();
                MinecraftRedux.LOGGER.debug("Could not attach scene color for in-place compositing", failure);
            }
        }
        return new TextureTarget(main.viewWidth, main.viewHeight, false, Minecraft.ON_OSX);
    }

    private static boolean bundledShaders(Minecraft client) {
        // In-place feedback is safe only with the bundled vertex coverage, blend mode and texel fetch.
        var resources = client.getResourceManager();
        var mod = FabricLoader.getInstance().getModContainer(MinecraftRedux.MOD_ID).orElseThrow();
        try {
            for (String file : List.of("color_grade.json", "color_grade.fsh", "fullscreen.vsh")) {
                var id = MinecraftRedux.id("shaders/program/redux/" + file);
                var bundled = mod.findPath("assets/" + id.getNamespace() + "/" + id.getPath());
                if (bundled.isEmpty() || !matches(resources, id, Files.readAllBytes(bundled.get()))) return false;
            }
            // A resource pack may also customize the vanilla copy being skipped.
            var vanilla = client.getVanillaPackResources();
            for (String suffix : List.of(".json", ".fsh", ".vsh")) {
                var id = ResourceLocation.withDefaultNamespace("shaders/core/blit_screen" + suffix);
                var bundled = vanilla.getResource(PackType.CLIENT_RESOURCES, id);
                if (bundled == null) return false;
                try (var stream = bundled.get()) {
                    if (!matches(resources, id, stream.readAllBytes())) return false;
                }
            }
        } catch (IOException failure) {
            return false;
        }
        return true;
    }

    private static boolean matches(ResourceManager resources, ResourceLocation id, byte[] bundled) throws IOException {
        var active = resources.getResource(id);
        if (active.isEmpty()) return false;
        try (var stream = active.get().open()) {
            return Arrays.equals(stream.readAllBytes(), bundled);
        }
    }

    private static final class SceneColorAttachment extends RenderTarget {
        SceneColorAttachment(RenderTarget scene) {
            super(false);
            width = viewWidth = scene.viewWidth;
            height = viewHeight = scene.viewHeight;
            frameBufferId = GlStateManager.glGenFramebuffers();
            bindWrite(false);
            // RenderTarget owns the FBO only. Leave its texture IDs unset so destroyBuffers cannot delete scene textures.
            GlStateManager._glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0,
                    GL11.GL_TEXTURE_2D, scene.getColorTextureId(), 0);
        }

        @Override public void clear(boolean onOsx) {
            // Preserve the source texels until the fragment shader fetches them.
        }
    }

    private static void resetOnRenderThread() {
        if (!RenderSystem.isOnRenderThread()) { RenderSystem.recordRenderCall(AtmosphereRendering::resetOnRenderThread); return; }
        close();
        WATER.clear();
        WaterClarity.clear();
        BiomeAtmosphere.clear();
        skyExposure = Float.NaN;
        failed = false;
    }

    private static void close() {
        SUN.close();
        if (extractGlow != null) extractGlow.close();
        if (glowTarget != null) glowTarget.destroyBuffers();
        extractGlow = null;
        glowTarget = null;
        if (composite != null) composite.close();
        if (compositeOutput != null) compositeOutput.destroyBuffers();
        composite = null;
        compositeOutput = sceneTarget = null;
        sceneTexture = 0;
        width = height = 0;
    }

    private AtmosphereRendering() {}
}
