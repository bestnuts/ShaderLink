package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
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

    public static void renderGroup(
            ChunkSectionsToRender sections,
            ChunkSectionLayerGroup layerGroup,
            RenderPass commands,
            GpuSampler sampler,
            GpuTextureView atlas
    ) {
        BlockPipelineRenderer current = renderer;
        if (current != null) {
            current.renderGroup(sections, layerGroup, commands, sampler, atlas);
        }
    }

    public static synchronized void uninstall(BlockPipelineRenderer blockRenderer) {
        if (renderer == blockRenderer) {
            renderer = null;
        }
    }
}
