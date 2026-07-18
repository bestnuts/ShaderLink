package me.bestnuts.shaderlink.common.shader.binding;

public final class ShaderBindingException extends IllegalArgumentException {

    public ShaderBindingException(String message) {
        super(message);
    }

    public ShaderBindingException(String message, Throwable cause) {
        super(message, cause);
    }
}
