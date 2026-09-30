package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.binding.PassBindings;
import me.bestnuts.shaderlink.fabric.binding.TextureBinding;
import me.bestnuts.shaderlink.fabric.shader.MinecraftCompiledProgram;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

final class MinecraftFullscreenPassDevice implements FullscreenPassDevice {

    @Override
    public void draw(CompiledRenderPass pass, RenderTarget output, PassBindings bindings) {
        RenderSystem.assertOnRenderThread();
        MinecraftCompiledProgram program = program(pass);
        RenderTarget outputTarget = Objects.requireNonNull(output, "output");
        PassBindings passBindings = Objects.requireNonNull(bindings, "bindings");
        CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();

        try (RenderPass renderPass = commandEncoder.createRenderPass(
                () -> "ShaderLink " + pass.prepared().definition().name(),
                Objects.requireNonNull(outputTarget.getColorTextureView(), "output color texture"),
                Optional.empty()
        )) {
            renderPass.setPipeline(program.compiledPipeline());

            for (Map.Entry<String, GpuBufferSlice> uniform : passBindings.uniformBlocks().entrySet()) {
                renderPass.setUniform(uniform.getKey(), uniform.getValue());
            }
            for (Map.Entry<String, TextureBinding> texture : passBindings.textures().entrySet()) {
                renderPass.setUniform(
                        texture.getKey(),
                        texture.getValue().texture(),
                        texture.getValue().sampler()
                );
            }

            renderPass.draw(3, 1, 0, 0);
        }
    }

    @Override
    public void copy(RenderTarget source, RenderTarget destination) {
        RenderSystem.assertOnRenderThread();
        RenderTarget input = Objects.requireNonNull(source, "source");
        RenderTarget output = Objects.requireNonNull(destination, "destination");

        if (input.width != output.width || input.height != output.height) {
            throw new IllegalArgumentException("render target dimensions must match");
        }

        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
                Objects.requireNonNull(input.getColorTexture(), "source color texture"),
                Objects.requireNonNull(output.getColorTexture(), "destination color texture"),
                0,
                0,
                0,
                0,
                0,
                input.width,
                input.height
        );
    }

    private MinecraftCompiledProgram program(CompiledRenderPass pass) {
        if (pass.program() instanceof MinecraftCompiledProgram program) {
            return program;
        }
        throw new IllegalArgumentException("compiled pass was not created by MinecraftRenderBackend");
    }
}
