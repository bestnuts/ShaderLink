package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.IndexType;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.shader.MinecraftCompiledProgram;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;

final class MinecraftBlockPassDevice implements BlockPassDevice {

    @Override
    public void draw(
            CompiledRenderPass pass,
            ChunkSectionsToRender sections,
            ChunkSectionLayerGroup layerGroup
    ) {
        RenderSystem.assertOnRenderThread();
        CompiledRenderPass renderPass = Objects.requireNonNull(pass, "pass");
        ChunkSectionsToRender chunkSections = Objects.requireNonNull(sections, "sections");
        ChunkSectionLayerGroup group = Objects.requireNonNull(layerGroup, "layerGroup");
        MinecraftCompiledProgram program = program(renderPass);
        RenderTarget target = group.outputTarget();
        RenderSystem.AutoStorageIndexBuffer sequential = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        GpuBuffer indexBuffer = chunkSections.maxIndicesRequired() == 0
                ? null
                : sequential.getBuffer(chunkSections.maxIndicesRequired());
        IndexType indexType = chunkSections.maxIndicesRequired() == 0 ? null : sequential.type();

        try (RenderPass commands = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "ShaderLink block " + renderPass.prepared().definition().name(),
                Objects.requireNonNull(target.getColorTextureView(), "block color target"),
                Optional.empty(),
                Objects.requireNonNull(target.getDepthTextureView(), "block depth target"),
                OptionalDouble.empty()
        )) {
            RenderSystem.bindDefaultUniforms(commands);
            commands.setPipeline(program.pipeline());
            bindTextures(commands, renderPass, chunkSections);
            drawLayers(commands, renderPass, chunkSections, group, indexBuffer, indexType);
        }
    }

    private void bindTextures(
            RenderPass commands,
            CompiledRenderPass pass,
            ChunkSectionsToRender sections
    ) {
        List<String> samplers = pass.prepared().program().bindings().samplerNames();
        GpuSampler atlasSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR, true);
        commands.bindTexture("Sampler0", sections.textureView(), atlasSampler);
        if (samplers.contains("Sampler2")) {
            commands.bindTexture(
                    "Sampler2",
                    Minecraft.getInstance().gameRenderer.lightmap(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)
            );
        }
    }

    private void drawLayers(
            RenderPass commands,
            CompiledRenderPass pass,
            ChunkSectionsToRender sections,
            ChunkSectionLayerGroup group,
            GpuBuffer indexBuffer,
            IndexType indexType
    ) {
        for (ChunkSectionLayer layer : group.layers()) {
            if (!BlockLayerSelection.contains(
                    pass.prepared().definition().renderState(),
                    layer
            )) {
                continue;
            }
            Int2ObjectOpenHashMap<List<RenderPass.Draw<GpuBufferSlice[]>>> groups =
                    sections.drawGroupsPerLayer().get(layer);
            if (groups == null) {
                continue;
            }
            for (List<RenderPass.Draw<GpuBufferSlice[]>> draws : groups.values()) {
                if (!draws.isEmpty()) {
                    List<RenderPass.Draw<GpuBufferSlice[]>> ordered = BlockDrawOrder.order(layer, draws);
                    commands.drawMultipleIndexed(
                            ordered,
                            indexBuffer,
                            indexType,
                            List.of("ChunkSection"),
                            sections.chunkSectionInfos()
                    );
                }
            }
        }
    }

    private MinecraftCompiledProgram program(CompiledRenderPass pass) {
        if (pass.program() instanceof MinecraftCompiledProgram program) {
            return program;
        }
        throw new IllegalArgumentException("Block pass was not compiled by MinecraftRenderBackend");
    }
}
