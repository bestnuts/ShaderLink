package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;

interface BlockPassDevice {

    void draw(
            CompiledRenderPass pass,
            ChunkSectionsToRender sections,
            ChunkSectionLayerGroup layerGroup,
            RenderPass commands,
            GpuSampler sampler,
            GpuTextureView atlas
    );
}
