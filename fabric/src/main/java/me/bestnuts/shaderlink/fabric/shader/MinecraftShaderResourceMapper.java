package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.api.shader.ShaderResourceRoot;
import net.minecraft.IdentifierException;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.util.Objects;

final class MinecraftShaderResourceMapper {

    MinecraftShaderLocation map(ShaderResource resource) throws IOException {
        ShaderResource shaderResource = Objects.requireNonNull(resource, "resource");

        try {
            ShaderResourceRoot root = ShaderResourceRoot.resolve(shaderResource);
            Identifier fileIdentifier = Identifier.fromNamespaceAndPath(
                    shaderResource.namespace(),
                    shaderResource.path()
            );
            ShaderType shaderType = ShaderType.byLocation(fileIdentifier);

            if (shaderType == null) {
                throw new IOException("Unsupported Minecraft shader resource: " + shaderResource);
            }

            Identifier shaderIdentifier = root == ShaderResourceRoot.VANILLA
                    ? shaderType.idConverter().fileToId(fileIdentifier)
                    : isolatedIdentifier(shaderResource);
            return new MinecraftShaderLocation(shaderIdentifier, shaderType);
        } catch (IdentifierException | IllegalArgumentException exception) {
            throw new IOException("Invalid Minecraft shader resource: " + shaderResource, exception);
        }
    }

    private Identifier isolatedIdentifier(ShaderResource resource) {
        String path = resource.path();
        int extension = path.lastIndexOf('.');
        String relative = path.substring(ShaderResourceRoot.SHADERLINK.path().length(), extension);
        return Identifier.fromNamespaceAndPath(resource.namespace(), "shaderlink/" + relative);
    }
}
