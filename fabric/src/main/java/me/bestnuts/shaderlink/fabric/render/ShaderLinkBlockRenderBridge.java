package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class ShaderLinkBlockRenderBridge {

    private static volatile @Nullable BlockPipelineRenderer renderer;

    private ShaderLinkBlockRenderBridge() {
    }

    public static synchronized void install(BlockPipelineRenderer blockRenderer) {
        if (renderer != null) {
            throw new IllegalStateException("ShaderLink block render bridge is already installed");
        }
        renderer = Objects.requireNonNull(blockRenderer, "blockRenderer");
    }

    public static void capture(ChunkSectionsToRender sections) {
        BlockPipelineRenderer current = renderer;
        if (current != null) {
            current.capture(sections);
        }
    }

    public static void capture(ChunkSectionsToRender sections, GpuBufferSlice projection) {
        BlockPipelineRenderer current = renderer;
        if (current != null) {
            current.capture(sections, projection);
        }
    }

    public static void renderOpaque() {
        BlockPipelineRenderer current = renderer;
        if (current != null) {
            current.renderOpaque();
        }
    }

    public static void prepareDepth(RenderTarget target) {
        BlockPipelineRenderer current = renderer;
        if (current != null) {
            current.prepareDepth(target);
        }
    }

    public static void renderTranslucent() {
        BlockPipelineRenderer current = renderer;
        if (current != null) {
            current.renderTranslucent();
        }
    }

    public static void endFrame() {
        BlockPipelineRenderer current = renderer;
        if (current != null) {
            current.endFrame();
        }
    }

    public static synchronized void uninstall(BlockPipelineRenderer blockRenderer) {
        if (renderer == blockRenderer) {
            renderer = null;
        }
    }
}
