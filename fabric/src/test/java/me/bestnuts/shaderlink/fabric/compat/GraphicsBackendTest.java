package me.bestnuts.shaderlink.fabric.compat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphicsBackendTest {

    @Test
    void recognizesTheBackendNamesMinecraftReports() {
        assertTrue(GraphicsBackend.isOpenGlName("OpenGL"));
        assertFalse(GraphicsBackend.isOpenGlName("Vulkan"));
        assertFalse(GraphicsBackend.isOpenGlName(""));
    }
}
