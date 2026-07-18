package me.bestnuts.shaderlink.fabric.render;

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

    public static void renderOpaque() {
        BlockPipelineRenderer current = renderer;
        if (current != null) {
            current.renderOpaque();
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
