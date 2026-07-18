package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

public final class PipelineFrameRenderer {

    private static final Logger LOGGER = LoggerFactory.getLogger(PipelineFrameRenderer.class);

    private final PipelineStageRenderer fullscreen;
    private final Map<WorldRenderStage, PipelineStageRenderer> worldStages;

    public PipelineFrameRenderer(
            CompiledPipelineRegistry registry,
            RenderPassExecutorRegistry executors
    ) {
        CompiledPipelineRegistry pipelines = Objects.requireNonNull(registry, "registry");
        RenderPassExecutorRegistry passExecutors = Objects.requireNonNull(executors, "executors");
        this.fullscreen = stage(pipelines, passExecutors, RenderPassType.FULLSCREEN);
        EnumMap<WorldRenderStage, PipelineStageRenderer> stages = new EnumMap<>(WorldRenderStage.class);
        for (WorldRenderStage worldStage : WorldRenderStage.values()) {
            stages.put(worldStage, stage(pipelines, passExecutors, worldStage));
        }
        this.worldStages = Map.copyOf(stages);
    }

    private PipelineFrameRenderer(
            PipelineStageRenderer fullscreen,
            Map<WorldRenderStage, PipelineStageRenderer> worldStages
    ) {
        this.fullscreen = Objects.requireNonNull(fullscreen, "fullscreen");
        this.worldStages = Map.copyOf(Objects.requireNonNull(worldStages, "worldStages"));
    }

    private static PipelineStageRenderer stage(
            CompiledPipelineRegistry registry,
            RenderPassExecutorRegistry executors,
            RenderPassType type
    ) {
        return new PipelineStageRenderer(
                registry,
                (pipelines, target) -> executors.execute(type, pipelines, target),
                exception -> LOGGER.error(
                        "ShaderLink {} execution failed and was disabled until the next resource reload",
                        type,
                        exception
                )
        );
    }

    private static PipelineStageRenderer stage(
            CompiledPipelineRegistry registry,
            RenderPassExecutorRegistry executors,
            WorldRenderStage worldStage
    ) {
        return new PipelineStageRenderer(
                registry,
                (pipelines, target) -> executors.execute(worldStage, pipelines, target),
                exception -> LOGGER.error(
                        "ShaderLink {} execution failed and was disabled until the next resource reload",
                        worldStage,
                        exception
                )
        );
    }

    PipelineFrameRenderer(
            CompiledPipelineRegistry registry,
            PipelineExecutor executor,
            Consumer<RuntimeException> failureHandler
    ) {
        this(
                new PipelineStageRenderer(registry, executor, failureHandler),
                Map.of()
        );
    }

    public void render(RenderTarget target) {
        renderWorldStage(WorldRenderStage.WORLD_END, target);
        fullscreen.render(target);
    }

    public void renderTerrain(RenderTarget target) {
        renderTerrain(WorldRenderStage.AFTER_OPAQUE_TERRAIN, target);
    }

    public void renderTerrain(WorldRenderStage worldStage, RenderTarget target) {
        renderWorldStage(worldStage, target);
    }

    public void renderWorldStage(WorldRenderStage worldStage, RenderTarget target) {
        PipelineStageRenderer renderer = worldStages.get(Objects.requireNonNull(worldStage, "worldStage"));
        if (renderer != null) {
            renderer.render(target);
        }
    }

    public void reset() {
        fullscreen.reset();
        worldStages.values().forEach(PipelineStageRenderer::reset);
    }
}
