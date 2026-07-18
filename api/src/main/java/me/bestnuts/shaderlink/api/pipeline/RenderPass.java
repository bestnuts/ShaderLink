package me.bestnuts.shaderlink.api.pipeline;

import me.bestnuts.shaderlink.api.shader.ShaderProgram;

import java.util.Optional;

public interface RenderPass {

    String name();

    RenderPassType type();

    Optional<WorldRenderStage> worldStage();

    ShaderProgram program();

    BlendMode blendMode();

    RenderState renderState();

    int priority();
}
