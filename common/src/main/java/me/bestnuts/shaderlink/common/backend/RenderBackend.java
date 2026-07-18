package me.bestnuts.shaderlink.common.backend;

import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;

@FunctionalInterface
public interface RenderBackend {

    CompiledProgram compile(PreparedRenderPass renderPass);
}
