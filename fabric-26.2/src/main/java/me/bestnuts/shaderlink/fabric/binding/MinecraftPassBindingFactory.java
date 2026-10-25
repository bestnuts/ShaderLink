package me.bestnuts.shaderlink.fabric.binding;

import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;
import me.bestnuts.shaderlink.fabric.shader.MinecraftProgramVariant;
import me.bestnuts.shaderlink.fabric.shader.MinecraftShaderEnvironments;
import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class MinecraftPassBindingFactory {

    private final MinecraftUniformBufferManager uniformBuffers;
    private final MinecraftTextureBindingResolver textures;

    public MinecraftPassBindingFactory(MinecraftUniformBufferManager uniformBuffers) {
        this(uniformBuffers, new MinecraftTextureBindingResolver());
    }

    MinecraftPassBindingFactory(
            MinecraftUniformBufferManager uniformBuffers,
            MinecraftTextureBindingResolver textures
    ) {
        this.uniformBuffers = Objects.requireNonNull(uniformBuffers, "uniformBuffers");
        this.textures = Objects.requireNonNull(textures, "textures");
    }

    public PassBindings create(CompiledRenderPass renderPass, RenderTarget input) {
        return create(renderPass, input, input);
    }

    public PassBindings create(
            CompiledRenderPass renderPass,
            RenderTarget colorInput,
            RenderTarget depthSource
    ) {
        CompiledRenderPass pass = Objects.requireNonNull(renderPass, "renderPass");
        RenderTarget inputTarget = Objects.requireNonNull(colorInput, "colorInput");
        RenderTarget depthTarget = Objects.requireNonNull(depthSource, "depthSource");
        Map<String, TextureBinding> textures = new LinkedHashMap<>();
        ShaderBindings bindings = MinecraftShaderEnvironments.variantBindings(
                pass.prepared(),
                MinecraftProgramVariant.DEFAULT
        );

        for (String sampler : bindings.samplerNames()) {
            textures.put(sampler, this.textures.resolve(sampler, inputTarget, depthTarget));
        }

        return new PassBindings(
                uniformBuffers.update(bindings.uniformBlockNames()),
                textures
        );
    }
}
