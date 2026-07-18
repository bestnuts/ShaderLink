package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.blaze3d.shaders.ShaderType;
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
