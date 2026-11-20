package com.haugen.redux.client.atmosphere;

import com.haugen.redux.MinecraftRedux;
import com.mojang.blaze3d.pipeline.MainTarget;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.joml.Matrix4f;
import org.lwjgl.opengl.ARBTextureBarrier;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** World-only presentation; never replaces spectator post effects or processes the HUD/hand. */
public final class AtmosphereRendering {
    private static final WaterSurfaceFog WATER = new WaterSurfaceFog();
    private static final HeatHaze HEAT = new HeatHaze();
    private static final List<PostPass> PASSES = new ArrayList<>(4);
    private static final Matrix4f INVERSE_PROJECTION = new Matrix4f();
    private static RenderTarget bloom, blur, compositeOutput, heatOutput, sceneTarget;
    private static PostPass extract, composite, heatComposite;
    private static int width, height, sceneTexture;
    private static boolean failed;

    public static void register() {
        SkyHorizon.register();
        var config = AtmosphereConfig.INSTANCE;
        WorldRenderEvents.LAST.register(context -> {
            if (!config.enabled) return;
            WATER.render(context);
            boolean glow = config.bloom && config.bloomStrength > 0;
            boolean grade = config.colorGrading && (config.contrast != 1 || config.vibrance != 0);
            float heat = HEAT.update(context);
            if (glow || grade || heat > 0 || SkyHorizon.blendsTerrain()) renderPresentation(context, glow, grade, heat);
        });
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override public ResourceLocation getFabricId() { return MinecraftRedux.id("atmosphere"); }
            @Override public void onResourceManagerReload(ResourceManager manager) { resetOnRenderThread(); }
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

    private static void renderPresentation(WorldRenderContext context, boolean glow, boolean grade, float heat) {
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
                // 1.21.1's effect loader assumes minecraft: for program paths; keep our assets owned by Redux.
                ResourceProvider programs = programs(client);
                bloom = new TextureTarget(Math.max(1, width / 4), Math.max(1, height / 4), false, Minecraft.ON_OSX);
                blur = new TextureTarget(Math.max(1, width / 4), Math.max(1, height / 4), false, Minecraft.ON_OSX);
                bloom.setFilterMode(GL11.GL_LINEAR);
                blur.setFilterMode(GL11.GL_LINEAR);
                extract = pass(programs, "bloom_extract", main, bloom);
                extract.addAuxAsset("DepthSampler", main::getDepthTextureId, width, height);
                pass(programs, "bloom_blur", bloom, blur).getEffect().safeGetUniform("Direction").set(1F, 0F);
                pass(programs, "bloom_blur", blur, bloom).getEffect().safeGetUniform("Direction").set(0F, 1F);
                compositeOutput = compositeTarget(main, client);
                composite = colorPass(programs, main, compositeOutput);
            }
            var output = compositeOutput;
            var presentation = composite;
            if (heat > 0 && output instanceof SceneColorAttachment) {
                // Refraction reads neighboring pixels, so it needs a separate draw target.
                if (heatComposite == null) {
                    heatOutput = new TextureTarget(width, height, false, Minecraft.ON_OSX);
                    heatComposite = colorPass(programs(client), main, heatOutput);
                }
                output = heatOutput;
                presentation = heatComposite;
            }
            var config = AtmosphereConfig.INSTANCE;
            INVERSE_PROJECTION.set(context.projectionMatrix()).invert();
            float fogEnd = Math.max(1, Math.min(RenderSystem.getShaderFogEnd(), client.options.getEffectiveRenderDistance() * 16F));
            float fogStart = Math.clamp(RenderSystem.getShaderFogStart(), 0, fogEnd * 0.7F);
            // Local highlights only: stop before fog dominates the terrain, even with fog disabled.
            float bloomEnd = Math.min(64, fogEnd * 0.65F);
            extract.getEffect().safeGetUniform("InverseProjection").set(INVERSE_PROJECTION);
            extract.getEffect().safeGetUniform("BloomRange").set(bloomEnd * 0.4F, bloomEnd);
            extract.getEffect().safeGetUniform("Threshold").set(config.bloomThreshold);
            var effect = presentation.getEffect();
            SkyHorizon.applyTerrainBlend(effect);
            effect.safeGetUniform("InverseProjection").set(INVERSE_PROJECTION);
            effect.safeGetUniform("FogRange").set(fogStart, fogEnd);
            effect.safeGetUniform("BloomStrength").set(glow ? config.bloomStrength : 0);
            effect.safeGetUniform("Contrast").set(grade ? config.contrast : 1);
            effect.safeGetUniform("Vibrance").set(grade ? config.vibrance : 0);
            effect.safeGetUniform("HeatStrength").set(heat);
            if (heat > 0) {
                float tick = context.world().getGameTime() % 480 + context.tickCounter().getGameTimeDeltaPartialTick(false);
                effect.safeGetUniform("HeatPhase").set(tick * ((float) (Math.PI * 2) / 480));
            }
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            if (glow) {
                main.setFilterMode(GL11.GL_LINEAR);
                for (int i = 0; i < 3; i++) PASSES.get(i).process(0);
                main.setFilterMode(GL11.GL_NEAREST);
            }
            if (output instanceof SceneColorAttachment) {
                // One fetch from the same pixel per fragment. Depth is absent from the draw FBO.
                ARBTextureBarrier.glTextureBarrier();
                RenderSystem.colorMask(true, true, true, false);
                try {
                    presentation.process(0);
                } finally {
                    RenderSystem.colorMask(true, true, true, true);
                }
            } else {
                if (heat > 0) main.setFilterMode(GL11.GL_LINEAR);
                presentation.process(0);
                main.bindWrite(true);
                output.blitToScreen(width, height);
            }
        } catch (IOException | RuntimeException exception) {
            close();
            failed = true;
            MinecraftRedux.LOGGER.error("Could not render Redux post effects; disabled until the next resource reload", exception);
        } finally {
            main.setFilterMode(GL11.GL_NEAREST);
            main.bindWrite(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
        }
    }

    private static ResourceProvider programs(Minecraft client) {
        return id -> client.getResourceManager().getResource(
                id.getNamespace().equals("minecraft") && id.getPath().startsWith("shaders/program/redux/")
                        ? MinecraftRedux.id(id.getPath()) : id);
    }

    private static PostPass colorPass(ResourceProvider programs, RenderTarget scene, RenderTarget output) throws IOException {
        var pass = pass(programs, "color_grade", scene, output);
        pass.addAuxAsset("BloomSampler", bloom::getColorTextureId, bloom.width, bloom.height);
        pass.addAuxAsset("DepthSampler", scene::getDepthTextureId, width, height);
        pass.getEffect().safeGetUniform("InPlace").set(output instanceof SceneColorAttachment ? 1 : 0);
        return pass;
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

    private static PostPass pass(ResourceProvider programs, String name, RenderTarget input, RenderTarget output) throws IOException {
        var pass = new PostPass(programs, "redux/" + name, input, output, false);
        pass.setOrthoMatrix(new Matrix4f()); // Our fullscreen vertex shader uses output dimensions directly.
        PASSES.add(pass);
        return pass;
    }

    private static void resetOnRenderThread() {
        if (!RenderSystem.isOnRenderThread()) { RenderSystem.recordRenderCall(AtmosphereRendering::resetOnRenderThread); return; }
        close();
        WATER.clear();
        HEAT.clear();
        WaterClarity.clear();
        failed = false;
    }

    private static void close() {
        for (var pass : PASSES) pass.close();
        PASSES.clear();
        if (bloom != null) bloom.destroyBuffers();
        if (blur != null) blur.destroyBuffers();
        if (compositeOutput != null) compositeOutput.destroyBuffers();
        if (heatOutput != null) heatOutput.destroyBuffers();
        bloom = null;
        blur = null;
        compositeOutput = heatOutput = sceneTarget = null;
        sceneTexture = 0;
        extract = composite = heatComposite = null;
        width = height = 0;
    }

    private AtmosphereRendering() {}
}
