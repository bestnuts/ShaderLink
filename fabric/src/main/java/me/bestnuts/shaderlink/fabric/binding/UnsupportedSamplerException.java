package me.bestnuts.shaderlink.fabric.binding;

public final class UnsupportedSamplerException extends RuntimeException {

    public UnsupportedSamplerException(String name) {
        super("Unsupported screen-space sampler: " + name);
    }
}
