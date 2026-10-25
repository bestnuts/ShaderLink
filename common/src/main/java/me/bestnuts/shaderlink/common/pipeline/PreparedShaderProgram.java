package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.shader.ShaderProgram;
import me.bestnuts.shaderlink.common.shader.ShaderSource;
import me.bestnuts.shaderlink.common.shader.ShaderStage;
import me.bestnuts.shaderlink.common.shader.binding.ProgramBindings;
import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;
import me.bestnuts.shaderlink.common.shader.preprocess.PreprocessorEnvironment;

import java.util.Objects;

public record PreparedShaderProgram(
        ShaderProgram definition,
        ShaderSource vertexSource,
        ShaderSource fragmentSource,
        ProgramBindings bindingAnalysis
) {

    public PreparedShaderProgram {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(vertexSource, "vertexSource");
        Objects.requireNonNull(fragmentSource, "fragmentSource");
        Objects.requireNonNull(bindingAnalysis, "bindingAnalysis");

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

    public PreparedShaderProgram(
            ShaderProgram definition,
            ShaderSource vertexSource,
            ShaderSource fragmentSource,
            ShaderBindings bindings
    ) {
        this(definition, vertexSource, fragmentSource, ProgramBindings.fixed(bindings));
    }

    /**
     * Bindings declared in any branch, ignoring conditional compilation.
     */
    public ShaderBindings bindings() {
        return bindingAnalysis.allBranches();
    }

    /**
     * Bindings a compiler sees when the shaders are compiled with the given macros.
     */
    public ShaderBindings bindings(PreprocessorEnvironment environment) {
        return bindingAnalysis.active(environment);
    }
}
