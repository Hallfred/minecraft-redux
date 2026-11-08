package com.haugen.redux.client.atmosphere;

import com.haugen.redux.MinecraftRedux;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/** World-only presentation; never replaces spectator post effects or processes the HUD/hand. */
public final class AtmosphereRendering {
    private static final WaterSurfaceFog WATER = new WaterSurfaceFog();
    private static final List<PostPass> PASSES = new ArrayList<>(4);
    private static final Matrix4f INVERSE_PROJECTION = new Matrix4f();
    private static RenderTarget bloom, blur, graded;
    private static PostPass extract, composite;
    private static int width, height;
    private static boolean failed;

    public static void register() {
        var config = AtmosphereConfig.INSTANCE;
        WorldRenderEvents.LAST.register(context -> {
            if (!config.enabled) return;
            WATER.render(context);
            boolean glow = config.bloom && config.bloomStrength > 0;
            boolean grade = config.colorGrading && (config.contrast != 1 || config.vibrance != 0);
            if (glow || grade) renderPresentation(context, glow, grade);
        });
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override public ResourceLocation getFabricId() { return MinecraftRedux.id("atmosphere"); }
            @Override public void onResourceManagerReload(ResourceManager manager) { resetOnRenderThread(); }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> resetOnRenderThread());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> resetOnRenderThread());
    }

    private static void renderPresentation(WorldRenderContext context, boolean glow, boolean grade) {
        if (failed) return;
        var client = Minecraft.getInstance();
        var main = client.getMainRenderTarget();
        if (main.viewWidth < 4 || main.viewHeight < 4) return;
        try {
            if (composite == null || width != main.viewWidth || height != main.viewHeight) {
                close();
                width = main.viewWidth;
                height = main.viewHeight;
                // 1.21.1's effect loader assumes minecraft: for program paths; keep our assets owned by Redux.
                ResourceProvider programs = id -> client.getResourceManager().getResource(
                        id.getNamespace().equals("minecraft") && id.getPath().startsWith("shaders/program/redux/")
                                ? MinecraftRedux.id(id.getPath()) : id);
                bloom = new TextureTarget(Math.max(1, width / 4), Math.max(1, height / 4), false, Minecraft.ON_OSX);
                blur = new TextureTarget(Math.max(1, width / 4), Math.max(1, height / 4), false, Minecraft.ON_OSX);
                graded = new TextureTarget(width, height, false, Minecraft.ON_OSX);
                bloom.setFilterMode(GL11.GL_LINEAR);
                blur.setFilterMode(GL11.GL_LINEAR);
                extract = pass(programs, "bloom_extract", main, bloom);
                extract.addAuxAsset("DepthSampler", main::getDepthTextureId, width, height);
                pass(programs, "bloom_blur", bloom, blur).getEffect().safeGetUniform("Direction").set(1F, 0F);
                pass(programs, "bloom_blur", blur, bloom).getEffect().safeGetUniform("Direction").set(0F, 1F);
                composite = pass(programs, "color_grade", main, graded);
                composite.addAuxAsset("BloomSampler", bloom::getColorTextureId, bloom.width, bloom.height);
                composite.addAuxAsset("DepthSampler", main::getDepthTextureId, width, height);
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
            composite.getEffect().safeGetUniform("InverseProjection").set(INVERSE_PROJECTION);
            composite.getEffect().safeGetUniform("FogRange").set(fogStart, fogEnd);
            composite.getEffect().safeGetUniform("BloomStrength").set(glow ? config.bloomStrength : 0);
            composite.getEffect().safeGetUniform("Contrast").set(grade ? config.contrast : 1);
            composite.getEffect().safeGetUniform("Vibrance").set(grade ? config.vibrance : 0);
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            if (glow) {
                main.setFilterMode(GL11.GL_LINEAR);
                for (int i = 0; i < 3; i++) PASSES.get(i).process(0);
                main.setFilterMode(GL11.GL_NEAREST);
            }
            composite.process(0);
            main.bindWrite(true);
            // Copy color only; scene depth remains available to subsequent renderers.
            graded.blitToScreen(width, height);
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
        failed = false;
    }

    private static void close() {
        for (var pass : PASSES) pass.close();
        PASSES.clear();
        if (bloom != null) bloom.destroyBuffers();
        if (blur != null) blur.destroyBuffers();
        if (graded != null) graded.destroyBuffers();
        bloom = null;
        blur = null;
        graded = null;
        extract = composite = null;
        width = height = 0;
    }

    private AtmosphereRendering() {}
}
