package me.bestnuts.shaderlink.fabric.resource;

import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;

import java.util.List;
import java.util.Map;
import java.util.Objects;

record PipelineResourceLoadResult(
        List<ShaderPipeline> pipelines,
        Map<String, RuntimeException> failures
) {

    PipelineResourceLoadResult {
        pipelines = List.copyOf(Objects.requireNonNull(pipelines, "pipelines"));
        failures = Map.copyOf(Objects.requireNonNull(failures, "failures"));
    }
}
