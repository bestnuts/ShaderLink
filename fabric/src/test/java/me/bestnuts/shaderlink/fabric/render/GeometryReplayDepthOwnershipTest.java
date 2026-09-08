package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.ItemRenderMode;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class GeometryReplayDepthOwnershipTest {

    @Test
    void keepsReplacedItemsUnbiased() {
        assertFalse(OpenGlGeometryReplayDevice.biasesReplayedGeometry(
                RenderPassType.ITEM,
                ItemRenderMode.REPLACE
        ));
    }

    @Test
    void biasesPassesThatDrawAlongsideExistingGeometry() {
        assertTrue(OpenGlGeometryReplayDevice.biasesReplayedGeometry(
                RenderPassType.ITEM,
                ItemRenderMode.OVERLAY
        ));
        assertTrue(OpenGlGeometryReplayDevice.biasesReplayedGeometry(
                RenderPassType.ENTITY,
                ItemRenderMode.REPLACE
        ));
    }
}
