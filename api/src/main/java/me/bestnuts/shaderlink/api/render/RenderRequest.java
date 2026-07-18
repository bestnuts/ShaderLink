package me.bestnuts.shaderlink.api.render;

import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;

public interface RenderRequest {

    ShaderPipeline pipeline();

    RenderTarget target();
}
