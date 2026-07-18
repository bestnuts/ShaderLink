package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.blaze3d.shaders.ShaderType;
import me.bestnuts.shaderlink.api.shader.ShaderResource;
import net.minecraft.IdentifierException;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.util.Objects;

final class MinecraftShaderResourceMapper {

    private static final String SHADER_ROOT = "shaders/";

    MinecraftShaderLocation map(ShaderResource resource) throws IOException {
        ShaderResource shaderResource = Objects.requireNonNull(resource, "resource");

        try {
            Identifier fileIdentifier = Identifier.fromNamespaceAndPath(
                    shaderResource.namespace(),
                    shaderResource.path()
            );
            ShaderType shaderType = ShaderType.byLocation(fileIdentifier);

            if (shaderType == null || !fileIdentifier.getPath().startsWith(SHADER_ROOT)) {
                throw new IOException("Unsupported Minecraft shader resource: " + shaderResource);
            }

            Identifier shaderIdentifier = shaderType.idConverter().fileToId(fileIdentifier);
            return new MinecraftShaderLocation(shaderIdentifier, shaderType);
        } catch (IdentifierException exception) {
            throw new IOException("Invalid Minecraft shader resource: " + shaderResource, exception);
        }
    }
}
