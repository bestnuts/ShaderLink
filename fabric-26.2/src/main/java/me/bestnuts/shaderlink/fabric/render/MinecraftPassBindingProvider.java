package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.binding.MinecraftPassBindingFactory;
import me.bestnuts.shaderlink.fabric.binding.MinecraftUniformBufferManager;
import me.bestnuts.shaderlink.fabric.binding.PassBindings;

import java.util.Objects;

final class MinecraftPassBindingProvider implements PassBindingProvider {

    private final MinecraftPassBindingFactory bindingFactory;

    MinecraftPassBindingProvider(MinecraftUniformBufferManager uniformBuffers) {
        this.bindingFactory = new MinecraftPassBindingFactory(
                Objects.requireNonNull(uniformBuffers, "uniformBuffers")
        );
    }

    @Override
    public PassBindings create(
            CompiledRenderPass renderPass,
            RenderTarget colorInput,
            RenderTarget depthSource
    ) {
        return bindingFactory.create(renderPass, colorInput, depthSource);
    }
}
