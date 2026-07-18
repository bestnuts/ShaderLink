package me.bestnuts.shaderlink.fabric.resource;

import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;
import me.bestnuts.shaderlink.common.pipeline.PreparedPipeline;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

record PipelineReloadSnapshot(
        List<ShaderPipeline> resourcePipelines,
        List<PreparedPipeline> preparedPipelines,
        Set<String> preservedPipelineIds,
        Map<String, RuntimeException> failures
) {

    PipelineReloadSnapshot {
        resourcePipelines = List.copyOf(Objects.requireNonNull(resourcePipelines, "resourcePipelines"));
        preparedPipelines = List.copyOf(Objects.requireNonNull(preparedPipelines, "preparedPipelines"));
        preservedPipelineIds = Set.copyOf(Objects.requireNonNull(
                preservedPipelineIds,
                "preservedPipelineIds"
        ));
        failures = Map.copyOf(Objects.requireNonNull(failures, "failures"));
    }
}
