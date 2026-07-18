package me.bestnuts.shaderlink.api.pipeline;

import org.jspecify.annotations.Nullable;

import java.util.Collection;

public interface PipelineRegistry {

    void register(ShaderPipeline pipeline);

    @Nullable ShaderPipeline get(String id);

    Collection<ShaderPipeline> pipelines();
}
