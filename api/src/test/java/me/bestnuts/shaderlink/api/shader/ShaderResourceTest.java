package me.bestnuts.shaderlink.api.shader;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ShaderResourceTest {

    @Test
    void formatsNamespacedPath() {
        ShaderResource resource = new ShaderResource("shaderlink", "shaders/main.vsh");

        assertEquals("shaderlink:shaders/main.vsh", resource.toString());
    }

    @Test
    void parsesNamespacedPath() {
        ShaderResource resource = ShaderResource.parse("shaderlink:shaders/main.vsh");

        assertEquals("shaderlink", resource.namespace());
        assertEquals("shaders/main.vsh", resource.path());
    }

    @Test
    void rejectsInvalidParts() {
        assertThrows(NullPointerException.class, () -> new ShaderResource(null, "shaders/main.vsh"));
        assertThrows(NullPointerException.class, () -> new ShaderResource("shaderlink", null));
        assertThrows(IllegalArgumentException.class, () -> new ShaderResource(" ", "shaders/main.vsh"));
        assertThrows(IllegalArgumentException.class, () -> new ShaderResource("shaderlink", " "));
        assertThrows(NullPointerException.class, () -> ShaderResource.parse(null));
        assertThrows(IllegalArgumentException.class, () -> ShaderResource.parse("main.vsh"));
        assertThrows(IllegalArgumentException.class, () -> ShaderResource.parse(":main.vsh"));
        assertThrows(IllegalArgumentException.class, () -> ShaderResource.parse("shaderlink:"));
        assertThrows(IllegalArgumentException.class, () -> ShaderResource.parse("a:b:c"));
    }
}
