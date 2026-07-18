package me.bestnuts.shaderlink.fabric.uniform;

import me.bestnuts.shaderlink.api.uniform.UniformRegistry;

import java.util.Objects;

public final class ShaderLinkDefaultUniforms {

    private ShaderLinkDefaultUniforms() {
    }

    public static void register(UniformRegistry registry) {
        UniformRegistry uniformRegistry = Objects.requireNonNull(registry, "registry");
        MinecraftClientUniformStateSource source = new MinecraftClientUniformStateSource();
        uniformRegistry.register(new ShaderLinkWorldUniformProvider(source::world));
        uniformRegistry.register(new ShaderLinkPlayerUniformProvider(source::player));
        uniformRegistry.register(new ShaderLinkCameraUniformProvider(source::camera));
    }
}
