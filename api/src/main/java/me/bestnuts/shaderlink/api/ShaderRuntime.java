package me.bestnuts.shaderlink.api;

import me.bestnuts.shaderlink.api.pipeline.PipelineRegistry;
import me.bestnuts.shaderlink.api.render.RenderScheduler;
import me.bestnuts.shaderlink.api.uniform.UniformRegistry;

public interface ShaderRuntime {

    PipelineRegistry pipelineRegistry();

    UniformRegistry uniformRegistry();

    RenderScheduler renderScheduler();
}
