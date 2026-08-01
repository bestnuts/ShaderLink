package me.bestnuts.shaderlink.fabric.uniform;

import me.bestnuts.shaderlink.api.uniform.UniformRegistry;
import net.minecraft.client.multiplayer.ClientLevel;

import java.util.Objects;
import java.util.function.ToLongFunction;

public final class ShaderLinkDefaultUniforms {

    private ShaderLinkDefaultUniforms() {
    }

    public static void register(UniformRegistry registry, ToLongFunction<ClientLevel> clockTime) {
        UniformRegistry uniformRegistry = Objects.requireNonNull(registry, "registry");
        MinecraftClientUniformStateSource source = new MinecraftClientUniformStateSource(clockTime);
        uniformRegistry.register(new ShaderLinkWorldUniformProvider(source::world));
        uniformRegistry.register(new ShaderLinkPlayerUniformProvider(source::player));
        uniformRegistry.register(new ShaderLinkCameraUniformProvider(source::camera));
    }
}
