package me.bestnuts.shaderlink.common.shader;

import me.bestnuts.shaderlink.api.shader.ShaderResource;

import java.util.Objects;

public record ShaderSource(
        ShaderResource resource,
        ShaderStage stage,
        String content
) {

    public ShaderSource {
        Objects.requireNonNull(resource, "resource");
        Objects.requireNonNull(stage, "stage");
        Objects.requireNonNull(content, "content");

        if (content.isBlank()) {
            throw new IllegalArgumentException("shader source must not be blank");
        }
    }
}
