package me.bestnuts.shaderlink.common.pipeline;

import java.util.Map;
import java.util.Objects;

public record PipelineReloadResult(Map<String, RuntimeException> failures) {

    public PipelineReloadResult {
        failures = Map.copyOf(Objects.requireNonNull(failures, "failures"));
    }

    public boolean succeeded() {
        return failures.isEmpty();
    }
}
