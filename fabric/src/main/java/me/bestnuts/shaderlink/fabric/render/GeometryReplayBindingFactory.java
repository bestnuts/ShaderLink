package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;
import me.bestnuts.shaderlink.fabric.shader.MinecraftShaderEnvironments;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.binding.MinecraftUniformBufferManager;
import me.bestnuts.shaderlink.fabric.binding.PassBindings;
import me.bestnuts.shaderlink.fabric.binding.TextureBinding;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;

import java.util.LinkedHashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class GeometryReplayBindingFactory {

    private final MinecraftUniformBufferManager uniformBuffers;
    private final Map<CompiledRenderPass, Map<String, com.mojang.renderpearl.api.buffers.GpuBufferSlice>>
            frameUniforms = new IdentityHashMap<>();

    GeometryReplayBindingFactory(MinecraftUniformBufferManager uniformBuffers) {
        this.uniformBuffers = Objects.requireNonNull(uniformBuffers, "uniformBuffers");
    }

    PassBindings create(CompiledRenderPass pass, GeometryReplayState state) {
        CompiledRenderPass renderPass = Objects.requireNonNull(pass, "pass");
        GeometryReplayState replayState = Objects.requireNonNull(state, "state");
        Map<String, TextureBinding> textures = new LinkedHashMap<>();
        for (PreparedRenderType.Texture texture : replayState.textures()) {
            textures.put(texture.name(), new TextureBinding(texture.textureView(), texture.sampler()));
        }
        ShaderBindings bindings = MinecraftShaderEnvironments.openGlBindings(renderPass.prepared());
        List<String> samplerNames = bindings.samplerNames();
        Map<String, TextureBinding> selected = new LinkedHashMap<>();
        for (String samplerName : samplerNames) {
            TextureBinding texture = textures.get(samplerName);
            if (texture == null) {
                throw new IllegalStateException("Missing geometry replay texture binding: " + samplerName);
            }
            selected.put(samplerName, texture);
        }
        List<String> uniformNames = bindings.uniformBlockNames();
        Map<String, com.mojang.renderpearl.api.buffers.GpuBufferSlice> uniforms = new LinkedHashMap<>(
                frameUniforms.computeIfAbsent(renderPass, this::resolveFrameUniforms)
        );
        if (uniformNames.contains("DynamicTransforms")) {
            uniforms.put("DynamicTransforms", replayState.dynamicTransforms());
        }
        if (uniformNames.contains("Projection")) {
            uniforms.put("Projection", replayState.projection());
        }
        return new PassBindings(uniforms, selected);
    }

    private Map<String, com.mojang.renderpearl.api.buffers.GpuBufferSlice> resolveFrameUniforms(
            CompiledRenderPass pass
    ) {
        List<String> names = MinecraftShaderEnvironments.openGlBindings(pass.prepared()).uniformBlockNames().stream()
                .filter(name -> !name.equals("DynamicTransforms") && !name.equals("Projection"))
                .toList();
        return uniformBuffers.update(names);
    }

    void beginFrame() {
        frameUniforms.clear();
    }
}
