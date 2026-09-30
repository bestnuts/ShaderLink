package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipeline;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

final class RenderPassScheduler {

    List<ScheduledRenderPass> schedule(
            Collection<? extends CompiledPipeline> pipelines,
            RenderPassType type
    ) {
        return schedule(pipelines, type, Optional.empty());
    }

    List<ScheduledRenderPass> schedule(
            Collection<? extends CompiledPipeline> pipelines,
            RenderPassType type,
            WorldRenderStage worldStage
    ) {
        return schedule(pipelines, type, Optional.of(Objects.requireNonNull(worldStage, "worldStage")));
    }

    List<ScheduledRenderPass> schedule(
            Collection<? extends CompiledPipeline> pipelines,
            WorldRenderStage worldStage
    ) {
        Collection<? extends CompiledPipeline> compiledPipelines = Objects.requireNonNull(pipelines, "pipelines");
        WorldRenderStage stage = Objects.requireNonNull(worldStage, "worldStage");
        List<ScheduledRenderPass> passes = new ArrayList<>();

        for (CompiledPipeline pipeline : compiledPipelines) {
            CompiledPipeline compiledPipeline = Objects.requireNonNull(pipeline, "pipeline");
            for (int index = 0; index < compiledPipeline.passes().size(); index++) {
                if (compiledPipeline.passes().get(index).prepared().definition().worldStage().orElse(null) == stage) {
                    passes.add(new ScheduledRenderPass(
                            compiledPipeline.id(),
                            index,
                            compiledPipeline.passes().get(index)
                    ));
                }
            }
        }

        sort(passes);
        return List.copyOf(passes);
    }

    private List<ScheduledRenderPass> schedule(
            Collection<? extends CompiledPipeline> pipelines,
            RenderPassType type,
            Optional<WorldRenderStage> worldStage
    ) {
        Collection<? extends CompiledPipeline> compiledPipelines = Objects.requireNonNull(pipelines, "pipelines");
        RenderPassType passType = Objects.requireNonNull(type, "type");
        List<ScheduledRenderPass> passes = new ArrayList<>();

        for (CompiledPipeline pipeline : compiledPipelines) {
            CompiledPipeline compiledPipeline = Objects.requireNonNull(pipeline, "pipeline");
            for (int index = 0; index < compiledPipeline.passes().size(); index++) {
                if (matches(compiledPipeline.passes().get(index), passType, worldStage)) {
                    passes.add(new ScheduledRenderPass(
                            compiledPipeline.id(),
                            index,
                            compiledPipeline.passes().get(index)
                    ));
                }
            }
        }

        sort(passes);
        return List.copyOf(passes);
    }

    private void sort(List<ScheduledRenderPass> passes) {
        passes.sort(Comparator
                .comparingInt((ScheduledRenderPass pass) -> pass.pass().prepared().definition().priority())
                .thenComparing(ScheduledRenderPass::pipelineId)
                .thenComparingInt(ScheduledRenderPass::passIndex));
    }

    private boolean matches(
            me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass pass,
            RenderPassType type,
            Optional<WorldRenderStage> worldStage
    ) {
        return pass.prepared().definition().type() == type
                && (worldStage.isEmpty() || pass.prepared().definition().worldStage().equals(worldStage));
    }
}
