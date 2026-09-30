package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class ShaderLinkRenderBridge {

    private static volatile @Nullable PipelineFrameRenderer renderer;
    private static volatile boolean levelRendered;

    private ShaderLinkRenderBridge() {
    }

    public static synchronized void install(PipelineFrameRenderer frameRenderer) {
        if (renderer != null) {
            throw new IllegalStateException("ShaderLink render bridge is already installed");
        }
        renderer = Objects.requireNonNull(frameRenderer, "frameRenderer");
    }

    public static void renderWorld(RenderTarget target) {
        PipelineFrameRenderer current = renderer;
        if (current != null) {
            current.renderWorld(target);
        }
    }

    public static void renderScreen(RenderTarget target) {
        PipelineFrameRenderer current = renderer;
        if (current != null) {
            current.renderScreen(target);
        }
    }

    public static void beginFrame() {
        levelRendered = false;
        PipelineFrameRenderer current = renderer;
        if (current != null) {
            current.beginFrame();
        }
    }

    /** Called from inside the level render, so a frame without a level never runs world passes. */
    public static void markLevelRendered() {
        levelRendered = true;
    }

    public static boolean levelRendered() {
        return levelRendered;
    }

    public static void captureGeometryDepth(RenderTarget target) {
        PipelineFrameRenderer current = renderer;
        if (current != null) {
            current.captureGeometryDepth(target);
        }
    }

    public static void renderTerrain(RenderTarget target) {
        renderTerrain(WorldRenderStage.AFTER_OPAQUE_TERRAIN, target);
    }

    public static void renderTerrain(WorldRenderStage worldStage, RenderTarget target) {
        renderWorldStage(worldStage, target);
    }

    public static void renderWorldStage(WorldRenderStage worldStage, RenderTarget target) {
        PipelineFrameRenderer current = renderer;
        if (current != null) {
            current.renderWorldStage(worldStage, target);
        }
    }

    public static synchronized void uninstall(PipelineFrameRenderer frameRenderer) {
        if (renderer == frameRenderer) {
            renderer = null;
        }
    }
}
