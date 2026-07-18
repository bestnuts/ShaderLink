package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;

import java.util.List;
import java.util.Objects;

public record PreparedPipeline(
        ShaderPipeline definition,
        List<PreparedRenderPass> passes
) {

    public PreparedPipeline {
        Objects.requireNonNull(definition, "definition");
        passes = List.copyOf(Objects.requireNonNull(passes, "passes"));

        if (passes.size() != definition.passes().size()) {
            throw new IllegalArgumentException("prepared pass count does not match its pipeline");
        }

        for (int index = 0; index < passes.size(); index++) {
            if (!passes.get(index).definition().name().equals(definition.passes().get(index).name())) {
                throw new IllegalArgumentException("prepared pass does not match pipeline index " + index);
            }
        }
    }

    public String id() {
        return definition.id();
    }
}
