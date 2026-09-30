package me.bestnuts.shaderlink.fabric.mixin.accessor;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChunkSectionsToRender.class)
public interface ChunkSectionsToRenderInvoker {

    /**
     * Draws the given layers with every chunk draw strategy Minecraft chose for this frame, using the
     * supplied pipelines in place of each layer's own. The second pipeline serves the multi-draw strategy.
     */
    @Invoker("renderLayers")
    void shaderlink$renderLayers(
            ChunkSectionLayer[] layers,
            GpuSampler sampler,
            RenderPass commands,
            GpuTextureView atlas,
            GpuTextureView lightmap,
            RenderPipeline pipeline,
            RenderPipeline multidrawPipeline
    );
}
