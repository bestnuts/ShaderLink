package me.bestnuts.shaderlink.api.shader;

import java.util.Objects;

public record ShaderProgramDefinition(
        ShaderResource vertexShader,
        ShaderResource fragmentShader
) implements ShaderProgram {

    public ShaderProgramDefinition {
        Objects.requireNonNull(vertexShader, "vertexShader");
        Objects.requireNonNull(fragmentShader, "fragmentShader");
    }
}
