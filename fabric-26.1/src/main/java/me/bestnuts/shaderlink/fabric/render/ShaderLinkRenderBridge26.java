package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class ShaderLinkRenderBridge26 {

    private static volatile @Nullable PipelineFrameRenderer26 renderer;

    private ShaderLinkRenderBridge26() {
    }

    public static synchronized void install(PipelineFrameRenderer26 frameRenderer) {
        if (renderer != null) throw new IllegalStateException("ShaderLink render bridge is already installed");
        renderer = Objects.requireNonNull(frameRenderer, "frameRenderer");
    }

    public static void beginFrame() {
        PipelineFrameRenderer26 current = renderer;
        if (current != null) current.beginFrame();
    }

    public static void render(RenderTarget target) {
        PipelineFrameRenderer26 current = renderer;
        if (current != null) current.render(target);
    }

    public static void render(WorldRenderStage stage, RenderTarget target) {
        PipelineFrameRenderer26 current = renderer;
        if (current != null) current.render(stage, target);
    }

    public static synchronized void uninstall(PipelineFrameRenderer26 frameRenderer) {
        if (renderer == frameRenderer) renderer = null;
    }
}
