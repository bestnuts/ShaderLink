package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.vertex.VertexFormat;
import me.bestnuts.shaderlink.api.pipeline.BlockRenderLayer;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.shader.MinecraftCompiledProgram;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;

import java.util.List;
import java.util.Objects;

public final class LegacyChunkPipeline21 {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private volatile List<ScheduledRenderPass> passes = List.of();

    public LegacyChunkPipeline21(CompiledPipelineRegistry pipelines) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
    }

    public void refresh() {
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.BLOCK);
    }

    public void render(ChunkSectionsToRender sections, ChunkSectionLayerGroup group, GpuSampler sampler, RenderPass commands) {
        if (passes.isEmpty()) return;
        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
        GpuBuffer indexBuffer = sections.maxIndicesRequired() == 0 ? null : indices.getBuffer(sections.maxIndicesRequired());
        VertexFormat.IndexType indexType = sections.maxIndicesRequired() == 0 ? null : indices.type();
        for (ScheduledRenderPass scheduled : passes) draw(scheduled.pass(), sections, group, sampler, commands, indexBuffer, indexType);
    }

    public void reset() {
        passes = List.of();
    }

    private void draw(CompiledRenderPass pass, ChunkSectionsToRender sections, ChunkSectionLayerGroup group, GpuSampler sampler, RenderPass commands, GpuBuffer indexBuffer, VertexFormat.IndexType indexType) {
        if (!(pass.program() instanceof MinecraftCompiledProgram program)) throw new IllegalArgumentException("Block pass was not compiled by MinecraftRenderBackend21");
        commands.setPipeline(program.pipeline());
        commands.bindTexture("Sampler0", sections.textureView(), sampler);
        for (ChunkSectionLayer layer : group.layers()) {
            if (!supports(pass, layer)) continue;
            List<RenderPass.Draw<GpuBufferSlice[]>> draws = sections.drawsPerLayer().get(layer);
            if (draws == null || draws.isEmpty()) continue;
            if (layer == ChunkSectionLayer.TRANSLUCENT) draws = draws.reversed();
            commands.drawMultipleIndexed(draws, indexBuffer, indexType, List.of("ChunkSection"), sections.chunkSectionInfos());
        }
    }

    private boolean supports(CompiledRenderPass pass, ChunkSectionLayer layer) {
        BlockRenderLayer blockLayer = switch (layer) {
            case SOLID -> BlockRenderLayer.SOLID;
            case CUTOUT -> BlockRenderLayer.CUTOUT;
            case TRANSLUCENT, TRIPWIRE -> BlockRenderLayer.TRANSLUCENT;
        };
        return pass.prepared().definition().renderState().blockLayers().contains(blockLayer);
    }
}
