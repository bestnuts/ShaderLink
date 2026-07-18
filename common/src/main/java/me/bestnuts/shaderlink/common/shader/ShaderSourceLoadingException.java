package me.bestnuts.shaderlink.common.shader;

import me.bestnuts.shaderlink.api.shader.ShaderResource;

import java.util.Locale;

public final class ShaderSourceLoadingException extends RuntimeException {

    public ShaderSourceLoadingException(ShaderResource resource, ShaderStage stage, Throwable cause) {
        super("Failed to load " + stage.name().toLowerCase(Locale.ROOT) + " shader: " + resource, cause);
    }
}
