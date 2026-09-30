package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import me.bestnuts.shaderlink.api.shader.ShaderResource;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MinecraftShaderResourceMapperTest {

    private final MinecraftShaderResourceMapper mapper = new MinecraftShaderResourceMapper();

    @Test
    void mapsVertexShaderFileToMinecraftShaderId() throws Exception {
        MinecraftShaderLocation location = mapper.map(
                new ShaderResource("shaderlink", "shaders/core/main.vsh")
        );

        assertEquals("shaderlink:core/main", location.identifier().toString());
        assertEquals(ShaderType.VERTEX, location.type());
    }

    @Test
    void mapsFragmentShaderFileToMinecraftShaderId() throws Exception {
        MinecraftShaderLocation location = mapper.map(
                new ShaderResource("shaderlink", "shaders/post/final.fsh")
        );

        assertEquals("shaderlink:post/final", location.identifier().toString());
        assertEquals(ShaderType.FRAGMENT, location.type());
    }

    @Test
    void mapsShaderLinkIsolatedShaderWithoutVanillaRoot() throws Exception {
        MinecraftShaderLocation location = mapper.map(
                new ShaderResource("shaderlink", "shaderlink/shaders/core/main.vsh")
        );

        assertEquals("shaderlink:shaderlink/core/main", location.identifier().toString());
        assertEquals(ShaderType.VERTEX, location.type());
    }

    @Test
    void rejectsResourcesOutsideMinecraftShaderRoot() {
        assertThrows(
                IOException.class,
                () -> mapper.map(new ShaderResource("shaderlink", "textures/main.vsh"))
        );
    }

    @Test
    void rejectsUnsupportedShaderExtensions() {
        assertThrows(
                IOException.class,
                () -> mapper.map(new ShaderResource("shaderlink", "shaders/core/main.glsl"))
        );
    }

    @Test
    void reportsInvalidMinecraftIdentifiers() {
        assertThrows(
                IOException.class,
                () -> mapper.map(new ShaderResource("ShaderLink", "shaders/core/main.vsh"))
        );
    }
}
