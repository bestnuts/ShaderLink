package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.ColorWriteMask;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinecraftColorTargetStateFactoryTest {

    private final MinecraftColorTargetStateFactory factory = new MinecraftColorTargetStateFactory();

    @Test
    void preservesAlphaForWorldStagePasses() {
        ColorTargetState terrain = factory.create(BlendMode.OPAQUE, ColorWriteMask.RGB);

        assertEquals(ColorTargetState.WRITE_COLOR, terrain.writeMask());
        assertTrue(terrain.writeRed());
        assertTrue(terrain.writeGreen());
        assertTrue(terrain.writeBlue());
        assertFalse(terrain.writeAlpha());
    }

    @Test
    void keepsFullscreenAlphaWritable() {
        ColorTargetState fullscreen = factory.create(BlendMode.OPAQUE, ColorWriteMask.RGBA);

        assertEquals(ColorTargetState.WRITE_ALL, fullscreen.writeMask());
        assertTrue(fullscreen.writeAlpha());
    }

    @Test
    void disablesAllColorWrites() {
        ColorTargetState state = factory.create(BlendMode.ALPHA, ColorWriteMask.NONE);

        assertEquals(ColorTargetState.WRITE_NONE, state.writeMask());
    }
}
