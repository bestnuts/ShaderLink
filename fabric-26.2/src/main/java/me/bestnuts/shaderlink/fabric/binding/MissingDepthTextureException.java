package me.bestnuts.shaderlink.fabric.binding;

public final class MissingDepthTextureException extends RuntimeException {

    public MissingDepthTextureException() {
        super("DepthSampler requires a render target with a depth texture");
    }
}
