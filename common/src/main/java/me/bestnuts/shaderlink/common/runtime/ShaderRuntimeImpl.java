package me.bestnuts.shaderlink.common.runtime;

import me.bestnuts.shaderlink.api.ShaderRuntime;
import me.bestnuts.shaderlink.api.pipeline.PipelineRegistry;
import me.bestnuts.shaderlink.api.render.RenderScheduler;
import me.bestnuts.shaderlink.api.uniform.UniformRegistry;

import java.util.Objects;

public final class ShaderRuntimeImpl implements ShaderRuntime {

    private final PipelineRegistry pipelineRegistry;
    private final UniformRegistry uniformRegistry;
    private final RenderScheduler renderScheduler;

    public ShaderRuntimeImpl(PipelineRegistry pipelineRegistry, UniformRegistry uniformRegistry, RenderScheduler renderScheduler) {
        this.pipelineRegistry = Objects.requireNonNull(pipelineRegistry, "pipelineRegistry");
        this.uniformRegistry = Objects.requireNonNull(uniformRegistry, "uniformRegistry");
        this.renderScheduler = Objects.requireNonNull(renderScheduler, "renderScheduler");
    }

    @Override
    public PipelineRegistry pipelineRegistry() {
        return pipelineRegistry;
    }

    @Override
    public UniformRegistry uniformRegistry() {
        return uniformRegistry;
    }

    @Override
    public RenderScheduler renderScheduler() {
        return renderScheduler;
    }
}
