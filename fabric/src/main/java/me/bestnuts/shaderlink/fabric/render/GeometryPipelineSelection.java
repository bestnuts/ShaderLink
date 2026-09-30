package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;

import java.util.List;
import java.util.Objects;

record GeometryPipelineSelection(RenderPipeline pipeline, List<String> samplerNames) {

    GeometryPipelineSelection {
        Objects.requireNonNull(pipeline, "pipeline");
        samplerNames = List.copyOf(Objects.requireNonNull(samplerNames, "samplerNames"));
    }
}
