package me.bestnuts.shaderlink.api.pipeline;

import java.util.List;

public interface ShaderPipeline {

    String id();

    List<RenderPass> passes();
}
