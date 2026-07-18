package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;

interface BlockPassDevice {

    void draw(
            CompiledRenderPass pass,
            ChunkSectionsToRender sections,
            ChunkSectionLayerGroup layerGroup
    );
}
