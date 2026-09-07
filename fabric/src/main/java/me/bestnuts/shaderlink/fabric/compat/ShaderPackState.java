package me.bestnuts.shaderlink.fabric.compat;

@FunctionalInterface
public interface ShaderPackState {

    boolean active();

    default boolean renderingShadowPass() {
        return false;
    }
}
