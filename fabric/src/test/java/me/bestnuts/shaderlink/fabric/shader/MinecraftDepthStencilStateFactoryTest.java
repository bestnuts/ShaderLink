package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import me.bestnuts.shaderlink.api.pipeline.DepthTest;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinecraftDepthStencilStateFactoryTest {

    private final MinecraftDepthStencilStateFactory factory = new MinecraftDepthStencilStateFactory();

    @Test
    void testsAgainstExistingDepthWithoutOverwritingIt() {
        for (RenderPassType type : new RenderPassType[]{
                RenderPassType.ENTITY,
                RenderPassType.BLOCK,
                RenderPassType.ITEM,
                RenderPassType.PARTICLE
        }) {
            DepthStencilState state = factory.geometry(type, DepthTest.LESS_EQUAL, false);

            assertEquals(CompareOp.LESS_THAN_OR_EQUAL, state.depthTest());
            assertFalse(state.writeDepth());
        }
    }

    @Test
    void mapsCustomGeometryDepthState() {
        DepthStencilState state = factory.geometry(RenderPassType.BLOCK, DepthTest.EQUAL, true);

        assertEquals(CompareOp.EQUAL, state.depthTest());
        assertTrue(state.writeDepth());
    }

    @Test
    void rejectsNonGeometryPasses() {
        assertThrows(
                IllegalArgumentException.class,
                () -> factory.geometry(RenderPassType.FULLSCREEN, DepthTest.ALWAYS, false)
        );
    }
}
