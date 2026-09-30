package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class ShaderLinkRenderBridge {

    private static volatile @Nullable PipelineFrameRenderer renderer;

    private ShaderLinkRenderBridge() {
    }

    public static synchronized void install(PipelineFrameRenderer frameRenderer) {
        if (renderer != null) {
            throw new IllegalStateException("ShaderLink render bridge is already installed");
        }
        renderer = Objects.requireNonNull(frameRenderer, "frameRenderer");
    }

    public static void render(RenderTarget target) {
        PipelineFrameRenderer current = renderer;
        if (current != null) {
            current.render(target);
        }
    }

    public static void beginFrame() {
        PipelineFrameRenderer current = renderer;
        if (current != null) {
            current.beginFrame();
        }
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
