package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import me.bestnuts.shaderlink.api.shader.ShaderResource;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MinecraftShaderSourceReaderTest {

    private static final ShaderResource RESOURCE = new ShaderResource(
            "shaderlink",
            "shaders/core/main.vsh"
    );

    @Test
    void readsPreprocessedSourceFromMinecraftLookup() throws Exception {
        AtomicReference<Identifier> requestedIdentifier = new AtomicReference<>();
        AtomicReference<ShaderType> requestedType = new AtomicReference<>();
        MinecraftShaderSourceReader reader = new MinecraftShaderSourceReader(
                new MinecraftShaderResourceMapper(),
                (identifier, type) -> {
                    requestedIdentifier.set(identifier);
                    requestedType.set(type);
                    return "#version 330\nvoid main() {}";
                }
        );

        String source = reader.read(RESOURCE);

        assertEquals("#version 330\nvoid main() {}", source);
        assertEquals("shaderlink:core/main", requestedIdentifier.get().toString());
        assertEquals(ShaderType.VERTEX, requestedType.get());
    }

    @Test
    void reportsMissingMinecraftShader() {
        MinecraftShaderSourceReader reader = new MinecraftShaderSourceReader(
                new MinecraftShaderResourceMapper(),
                (identifier, type) -> null
        );

        FileNotFoundException exception = assertThrows(
                FileNotFoundException.class,
                () -> reader.read(RESOURCE)
        );

        assertEquals(
                "Minecraft shader source not found: shaderlink:shaders/core/main.vsh",
                exception.getMessage()
        );
    }
}
