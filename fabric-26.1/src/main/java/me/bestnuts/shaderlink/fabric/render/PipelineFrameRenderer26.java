package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.fabric.binding.MinecraftUniformBufferManager;

import java.util.Objects;

public final class PipelineFrameRenderer26 implements AutoCloseable {

    private final CompiledPipelineRegistry pipelines;
    private final MinecraftUniformBufferManager uniformBuffers;
    private final FullscreenPipelineExecutor26 executor;

    public PipelineFrameRenderer26(CompiledPipelineRegistry pipelines, MinecraftUniformBufferManager uniformBuffers) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
        this.uniformBuffers = Objects.requireNonNull(uniformBuffers, "uniformBuffers");
        this.executor = new FullscreenPipelineExecutor26(uniformBuffers);
    }

    public void beginFrame() {
        uniformBuffers.beginFrame();
    }

    public void render(RenderTarget target) {
        executor.execute(pipelines.pipelines(), WorldRenderStage.WORLD_END, target);
        executor.execute(pipelines.pipelines(), RenderPassType.FULLSCREEN, target);
    }

    public void render(WorldRenderStage stage, RenderTarget target) {
        executor.execute(pipelines.pipelines(), stage, target);
    }

    @Override
    public void close() {
        executor.close();
        uniformBuffers.close();
    }
}
