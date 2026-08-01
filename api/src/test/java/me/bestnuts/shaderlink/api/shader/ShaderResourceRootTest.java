package me.bestnuts.shaderlink.api.shader;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ShaderResourceRootTest {

    @Test
    void resolvesVanillaAndShaderLinkRoots() {
        ShaderResource vanilla = ShaderResource.parse("minecraft:shaders/core/entity.vsh");
        ShaderResource shaderLink = ShaderResource.parse("example:shaderlink/shaders/core/entity.vsh");

        assertEquals(ShaderResourceRoot.VANILLA, ShaderResourceRoot.resolve(vanilla));
        assertEquals(ShaderResourceRoot.SHADERLINK, ShaderResourceRoot.resolve(shaderLink));
        assertTrue(ShaderResourceRoot.VANILLA.contains(vanilla));
        assertTrue(ShaderResourceRoot.SHADERLINK.contains(shaderLink));
        assertFalse(ShaderResourceRoot.VANILLA.contains(shaderLink));
    }

    @Test
    void rejectsUnscopedShaderResources() {
        ShaderResource resource = ShaderResource.parse("example:core/entity.vsh");

        assertThrows(IllegalArgumentException.class, () -> ShaderResourceRoot.resolve(resource));
    }
}
