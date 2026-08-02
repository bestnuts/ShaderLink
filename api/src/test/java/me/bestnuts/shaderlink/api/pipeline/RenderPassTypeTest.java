package me.bestnuts.shaderlink.api.pipeline;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RenderPassTypeTest {

    @Test
    void groupsRenderElementsByExecutionKind() {
        assertEquals(RenderExecutionKind.POST_PROCESS, RenderPassType.FULLSCREEN.executionKind());
        assertEquals(RenderExecutionKind.WORLD_STAGE, RenderPassType.TERRAIN.executionKind());
        assertEquals(RenderExecutionKind.WORLD_STAGE, RenderPassType.SKY.executionKind());
        assertEquals(RenderExecutionKind.GEOMETRY, RenderPassType.BLOCK.executionKind());
        assertEquals(RenderExecutionKind.GEOMETRY, RenderPassType.ENTITY.executionKind());
        assertEquals(RenderExecutionKind.GEOMETRY, RenderPassType.ITEM.executionKind());
        assertEquals(RenderExecutionKind.GEOMETRY, RenderPassType.PARTICLE.executionKind());
        assertEquals(RenderExecutionKind.GEOMETRY, RenderPassType.LINE.executionKind());
        assertEquals(RenderExecutionKind.GEOMETRY, RenderPassType.MAP.executionKind());
        assertEquals(RenderExecutionKind.UI, RenderPassType.GUI.executionKind());
        assertEquals(RenderExecutionKind.UI, RenderPassType.GUI_TEXTURED.executionKind());
        assertEquals(RenderExecutionKind.UI, RenderPassType.TEXT.executionKind());
        assertEquals(WorldRenderStage.AFTER_OPAQUE_TERRAIN, RenderPassType.TERRAIN.worldStage().orElseThrow());
        assertEquals(WorldRenderStage.AFTER_SKY, RenderPassType.SKY.worldStage().orElseThrow());
        assertEquals(WorldRenderStage.WORLD_END, RenderPassType.CLOUDS.worldStage().orElseThrow());
        assertTrue(RenderPassType.FULLSCREEN.worldStage().isEmpty());
    }
}
