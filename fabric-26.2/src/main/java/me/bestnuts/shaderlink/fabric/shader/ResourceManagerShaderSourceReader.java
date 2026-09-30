package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.common.shader.ShaderSourceReader;
import net.minecraft.IdentifierException;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public final class ResourceManagerShaderSourceReader implements ShaderSourceReader {

    private final ResourceManager resourceManager;

    public ResourceManagerShaderSourceReader(ResourceManager resourceManager) {
        this.resourceManager = Objects.requireNonNull(resourceManager, "resourceManager");
    }

    @Override
    public String read(ShaderResource resource) throws IOException {
        ShaderResource shaderResource = Objects.requireNonNull(resource, "resource");
        Identifier identifier;

        try {
            identifier = Identifier.fromNamespaceAndPath(shaderResource.namespace(), shaderResource.path());
        } catch (IdentifierException exception) {
            throw new IOException("Invalid shader resource: " + shaderResource, exception);
        }

        Resource minecraftResource = resourceManager.getResource(identifier)
                .orElseThrow(() -> new FileNotFoundException("Shader resource not found: " + shaderResource));

        try (InputStream input = minecraftResource.open()) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
