package me.bestnuts.shaderlink.common.shader;

import me.bestnuts.shaderlink.api.shader.ShaderResource;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ShaderSourceLoaderTest {

    private static final ShaderResource RESOURCE = new ShaderResource("shaderlink", "shaders/main.vsh");

    @Test
    void loadsShaderSource() {
        ShaderSourceLoader loader = new ShaderSourceLoader(resource -> "void main() {}");

        ShaderSource source = loader.load(RESOURCE, ShaderStage.VERTEX);

        assertEquals(RESOURCE, source.resource());
        assertEquals(ShaderStage.VERTEX, source.stage());
        assertEquals("void main() {}", source.content());
    }

    @Test
    void rejectsBlankShaderSource() {
        ShaderSourceLoader loader = new ShaderSourceLoader(resource -> " ");

        assertThrows(
                IllegalArgumentException.class,
                () -> loader.load(RESOURCE, ShaderStage.FRAGMENT)
        );
    }

    @Test
    void reportsResourceContextWhenReadingFails() {
        IOException failure = new IOException("resource unavailable");
        ShaderSourceLoader loader = new ShaderSourceLoader(resource -> {
            throw failure;
        });

        ShaderSourceLoadingException exception = assertThrows(
                ShaderSourceLoadingException.class,
                () -> loader.load(RESOURCE, ShaderStage.VERTEX)
        );

        assertEquals(
                "Failed to load vertex shader: shaderlink:shaders/main.vsh",
                exception.getMessage()
        );
        assertInstanceOf(IOException.class, exception.getCause());
    }

    @Test
    void rejectsMissingLoaderInputs() {
        assertThrows(NullPointerException.class, () -> new ShaderSourceLoader(null));

        ShaderSourceLoader loader = new ShaderSourceLoader(resource -> "void main() {}");

        assertThrows(NullPointerException.class, () -> loader.load(null, ShaderStage.VERTEX));
        assertThrows(NullPointerException.class, () -> loader.load(RESOURCE, null));
    }
}
