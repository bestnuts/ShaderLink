package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.commands.RenderPass;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class MinecraftGeometryUniformBindings {

    private final MinecraftUniformBufferManager uniformBuffers;
    private final Map<RenderPipeline, List<String>> pipelines = new IdentityHashMap<>();

    public MinecraftGeometryUniformBindings(MinecraftUniformBufferManager uniformBuffers) {
        this.uniformBuffers = Objects.requireNonNull(uniformBuffers, "uniformBuffers");
    }

    public boolean supports(String blockName) {
        return uniformBuffers.hasCustomBlock(blockName);
    }

    public synchronized void register(RenderPipeline pipeline, List<String> blockNames) {
        RenderPipeline renderPipeline = Objects.requireNonNull(pipeline, "pipeline");
        List<String> customBlocks = List.copyOf(Objects.requireNonNull(blockNames, "blockNames")).stream()
                .filter(this::supports)
                .toList();
        if (!customBlocks.isEmpty()) {
            pipelines.put(renderPipeline, customBlocks);
        }
    }

    public synchronized void unregister(RenderPipeline pipeline) {
        pipelines.remove(Objects.requireNonNull(pipeline, "pipeline"));
    }

    public void bind(RenderPass pass, RenderPipeline pipeline) {
        RenderPass renderPass = Objects.requireNonNull(pass, "pass");
        List<String> blockNames;
        synchronized (this) {
            blockNames = pipelines.get(Objects.requireNonNull(pipeline, "pipeline"));
        }
        if (blockNames == null) {
            return;
        }
        for (Map.Entry<String, GpuBufferSlice> binding : uniformBuffers.updateCustom(blockNames).entrySet()) {
            renderPass.setUniform(binding.getKey(), binding.getValue());
        }
    }

    public void beginFrame() {
        uniformBuffers.beginFrame();
        List<String> blockNames;
        synchronized (this) {
            blockNames = pipelines.values().stream()
                    .flatMap(List::stream)
                    .distinct()
                    .toList();
        }
        uniformBuffers.updateCustom(blockNames);
    }

    public synchronized void clear() {
        pipelines.clear();
    }
}
