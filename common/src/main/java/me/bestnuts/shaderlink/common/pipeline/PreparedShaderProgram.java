package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.shader.ShaderProgram;
import me.bestnuts.shaderlink.common.shader.ShaderSource;
import me.bestnuts.shaderlink.common.shader.ShaderStage;
import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;

import java.util.Objects;

public record PreparedShaderProgram(
        ShaderProgram definition,
        ShaderSource vertexSource,
        ShaderSource fragmentSource,
        ShaderBindings bindings
) {

    public PreparedShaderProgram {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(vertexSource, "vertexSource");
        Objects.requireNonNull(fragmentSource, "fragmentSource");
        Objects.requireNonNull(bindings, "bindings");

        if (vertexSource.stage() != ShaderStage.VERTEX) {
            throw new IllegalArgumentException("vertexSource must use the vertex stage");
        }
        if (fragmentSource.stage() != ShaderStage.FRAGMENT) {
            throw new IllegalArgumentException("fragmentSource must use the fragment stage");
        }
        if (!definition.vertexShader().equals(vertexSource.resource())) {
            throw new IllegalArgumentException("vertex source does not match its definition");
        }
        if (!definition.fragmentShader().equals(fragmentSource.resource())) {
            throw new IllegalArgumentException("fragment source does not match its definition");
        }
    }
}
