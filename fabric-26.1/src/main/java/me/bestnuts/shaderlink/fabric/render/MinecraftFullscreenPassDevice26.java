package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.binding.PassBindings;
import me.bestnuts.shaderlink.fabric.binding.TextureBinding;
import me.bestnuts.shaderlink.fabric.shader.MinecraftCompiledProgram;

import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;

final class MinecraftFullscreenPassDevice26 implements FullscreenPassDevice {

    @Override
    public void draw(CompiledRenderPass pass, RenderTarget output, PassBindings bindings) {
        RenderSystem.assertOnRenderThread();
        MinecraftCompiledProgram program = program(pass);
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        try (RenderPass renderPass = encoder.createRenderPass(
                () -> "ShaderLink " + pass.prepared().definition().name(),
                Objects.requireNonNull(output.getColorTextureView(), "output color texture"),
                OptionalInt.empty()
        )) {
            renderPass.setPipeline(program.pipeline());
            for (Map.Entry<String, GpuBufferSlice> uniform : bindings.uniformBlocks().entrySet()) {
                renderPass.setUniform(uniform.getKey(), uniform.getValue());
            }
            for (Map.Entry<String, TextureBinding> texture : bindings.textures().entrySet()) {
                renderPass.bindTexture(texture.getKey(), texture.getValue().texture(), texture.getValue().sampler());
            }
            renderPass.draw(0, 3);
        }
    }

    @Override
    public void copy(RenderTarget source, RenderTarget destination) {
        if (source.width != destination.width || source.height != destination.height) {
            throw new IllegalArgumentException("render target dimensions must match");
        }
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
                Objects.requireNonNull(source.getColorTexture(), "source color texture"),
                Objects.requireNonNull(destination.getColorTexture(), "destination color texture"),
                0,
                0,
                0,
                0,
                0,
                source.width,
                source.height
        );
    }

    private MinecraftCompiledProgram program(CompiledRenderPass pass) {
        if (pass.program() instanceof MinecraftCompiledProgram program) return program;
        throw new IllegalArgumentException("compiled pass was not created by MinecraftRenderBackend26");
    }
}
