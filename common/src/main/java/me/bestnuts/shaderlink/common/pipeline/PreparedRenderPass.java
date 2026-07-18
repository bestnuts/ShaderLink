package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.pipeline.RenderPass;

import java.util.Objects;

public record PreparedRenderPass(
        RenderPass definition,
        PreparedShaderProgram program
) {

    public PreparedRenderPass {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(program, "program");

        if (!definition.program().vertexShader().equals(program.definition().vertexShader())
                || !definition.program().fragmentShader().equals(program.definition().fragmentShader())) {
            throw new IllegalArgumentException("prepared program does not match its render pass");
        }
    }
}
