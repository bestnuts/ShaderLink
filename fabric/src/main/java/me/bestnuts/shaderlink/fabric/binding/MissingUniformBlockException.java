package me.bestnuts.shaderlink.fabric.binding;

public final class MissingUniformBlockException extends RuntimeException {

    public MissingUniformBlockException(String name) {
        super("No uniform block provider or Minecraft binding is available: " + name);
    }
}
