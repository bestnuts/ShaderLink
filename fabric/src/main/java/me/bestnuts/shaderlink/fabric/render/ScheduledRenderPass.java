package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;

import java.util.Objects;

record ScheduledRenderPass(
        String pipelineId,
        int passIndex,
        CompiledRenderPass pass
) {

    ScheduledRenderPass {
        pipelineId = Objects.requireNonNull(pipelineId, "pipelineId");
        Objects.requireNonNull(pass, "pass");
        if (passIndex < 0) {
            throw new IllegalArgumentException("passIndex must not be negative");
        }
    }
}
