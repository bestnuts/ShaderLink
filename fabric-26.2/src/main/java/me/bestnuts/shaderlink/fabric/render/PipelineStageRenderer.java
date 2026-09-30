package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipeline;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

final class PipelineStageRenderer {

    private final CompiledPipelineRegistry registry;
    private final PipelineExecutor executor;
    private final Consumer<RuntimeException> failureHandler;
    private boolean rendering;
    private boolean disabled;

    PipelineStageRenderer(
            CompiledPipelineRegistry registry,
            PipelineExecutor executor,
            Consumer<RuntimeException> failureHandler
    ) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.executor = Objects.requireNonNull(executor, "executor");
        this.failureHandler = Objects.requireNonNull(failureHandler, "failureHandler");
    }

    void render(RenderTarget target) {
        if (rendering || disabled) {
            return;
        }

        List<CompiledPipeline> pipelines = registry.pipelines();
        if (pipelines.isEmpty()) {
            return;
        }

        rendering = true;
        try {
            executor.execute(pipelines, Objects.requireNonNull(target, "target"));
        } catch (RuntimeException exception) {
            disabled = true;
            failureHandler.accept(exception);
        } finally {
            rendering = false;
        }
    }

    void reset() {
        disabled = false;
    }
}
