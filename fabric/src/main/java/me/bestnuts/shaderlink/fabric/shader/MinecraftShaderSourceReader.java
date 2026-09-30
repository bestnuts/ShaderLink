package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.common.shader.ShaderSourceReader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import org.jspecify.annotations.Nullable;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.function.BiFunction;

public final class MinecraftShaderSourceReader implements ShaderSourceReader {

    private final MinecraftShaderResourceMapper resourceMapper;
    private final BiFunction<Identifier, ShaderType, String> shaderLookup;

    public MinecraftShaderSourceReader() {
        this(
                new MinecraftShaderResourceMapper(),
                MinecraftShaderSourceReader::readVanillaShader
        );
    }

    MinecraftShaderSourceReader(
            MinecraftShaderResourceMapper resourceMapper,
            BiFunction<Identifier, ShaderType, String> shaderLookup
    ) {
        this.resourceMapper = Objects.requireNonNull(resourceMapper, "resourceMapper");
        this.shaderLookup = Objects.requireNonNull(shaderLookup, "shaderLookup");
    }

    private static @Nullable String readVanillaShader(Identifier identifier, ShaderType type) {
        Identifier file = type.idConverter().idToFile(identifier);
        return Minecraft.getInstance().getResourceManager().getResource(file).map(resource -> {
            try (InputStream input = resource.open()) {
                return new String(input.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        }).orElse(null);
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
