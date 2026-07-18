package me.bestnuts.shaderlink.api;

@FunctionalInterface
public interface ShaderRuntimeInitializer {

    void initialize(ShaderRuntime runtime);
}
