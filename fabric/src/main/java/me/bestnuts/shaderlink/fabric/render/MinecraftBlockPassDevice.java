package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.mixin.accessor.ChunkSectionsToRenderInvoker;
import me.bestnuts.shaderlink.fabric.shader.MinecraftCompiledProgram;
import me.bestnuts.shaderlink.fabric.shader.MinecraftProgramVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;

import java.util.Arrays;
import java.util.Objects;

/**
 * Replays the chunk layers of a group with a ShaderLink pipeline. Minecraft issues the draws, so every
 * chunk draw strategy it selects for the frame, including multi-draw, is covered.
 */
final class MinecraftBlockPassDevice implements BlockPassDevice {

    @Override
    public void draw(
            CompiledRenderPass pass,
            ChunkSectionsToRender sections,
            ChunkSectionLayerGroup layerGroup,
            RenderPass commands,
            GpuSampler sampler,
            GpuTextureView atlas
    ) {
        RenderSystem.assertOnRenderThread();
        CompiledRenderPass renderPass = Objects.requireNonNull(pass, "pass");
        ChunkSectionLayer[] layers = Arrays.stream(Objects.requireNonNull(layerGroup, "layerGroup").layers())
                .filter(layer -> BlockLayerSelection.contains(renderPass.prepared().definition().renderState(), layer))
                .toArray(ChunkSectionLayer[]::new);
        if (layers.length == 0) {
            return;
        }
        MinecraftCompiledProgram program = program(renderPass);
        RenderPass commandPass = Objects.requireNonNull(commands, "commands");
        RenderSystem.bindDefaultUniforms(commandPass);
        ((ChunkSectionsToRenderInvoker) Objects.requireNonNull(sections, "sections")).shaderlink$renderLayers(
                layers,
                Objects.requireNonNull(sampler, "sampler"),
                commandPass,
                Objects.requireNonNull(atlas, "atlas"),
                Minecraft.getInstance().gameRenderer.lightmap(),
                program.pipeline(MinecraftProgramVariant.DEFAULT),
                program.pipeline(MinecraftProgramVariant.BLOCK_MULTIDRAW)
        );
    }

    private MinecraftCompiledProgram program(CompiledRenderPass pass) {
        if (pass.program() instanceof MinecraftCompiledProgram program) {
            return program;
        }
        throw new IllegalArgumentException("Block pass was not compiled by MinecraftRenderBackend");
    }
}
