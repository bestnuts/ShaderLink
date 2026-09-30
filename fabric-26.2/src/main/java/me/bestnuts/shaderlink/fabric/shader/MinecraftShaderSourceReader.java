package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.blaze3d.shaders.ShaderType;
import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.common.shader.ShaderSourceReader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Objects;
import java.util.function.BiFunction;

public final class MinecraftShaderSourceReader implements ShaderSourceReader {

    private final MinecraftShaderResourceMapper resourceMapper;
    private final BiFunction<Identifier, ShaderType, String> shaderLookup;

    public MinecraftShaderSourceReader() {
        this(
                new MinecraftShaderResourceMapper(),
                (identifier, type) -> Minecraft.getInstance().getShaderManager().getShader(identifier, type)
        );
    }

    MinecraftShaderSourceReader(
            MinecraftShaderResourceMapper resourceMapper,
            BiFunction<Identifier, ShaderType, String> shaderLookup
    ) {
        this.resourceMapper = Objects.requireNonNull(resourceMapper, "resourceMapper");
        this.shaderLookup = Objects.requireNonNull(shaderLookup, "shaderLookup");
    }

    @Override
    public String read(ShaderResource resource) throws IOException {
        MinecraftShaderLocation location = resourceMapper.map(resource);
        String source = shaderLookup.apply(location.identifier(), location.type());

        if (source == null) {
            throw new FileNotFoundException("Minecraft shader source not found: " + resource);
        }

        return source;
    }
}
