package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import net.minecraft.resources.Identifier;

import java.util.Objects;

record MinecraftShaderLocation(
        Identifier identifier,
        ShaderType type
) {

    MinecraftShaderLocation {
        Objects.requireNonNull(identifier, "identifier");
        Objects.requireNonNull(type, "type");
    }
}
