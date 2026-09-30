package me.bestnuts.shaderlink.fabric.render;

import net.minecraft.client.renderer.RenderPipelines;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuiPipelineRendererTest {

    @Test
    void acceptsOnlyTheGenericTexturedGuiPipeline() {
        assertTrue(GuiPipelineRenderer.isTexturedGuiPipeline(RenderPipelines.GUI_TEXTURED));
        assertFalse(GuiPipelineRenderer.isTexturedGuiPipeline(RenderPipelines.VIGNETTE));
        assertFalse(GuiPipelineRenderer.isTexturedGuiPipeline(RenderPipelines.BLOCK_SCREEN_EFFECT));
        assertFalse(GuiPipelineRenderer.isTexturedGuiPipeline(RenderPipelines.FIRE_SCREEN_EFFECT));
        assertFalse(GuiPipelineRenderer.isTexturedGuiPipeline(RenderPipelines.GUI_NAUSEA_OVERLAY));
        assertFalse(GuiPipelineRenderer.isTexturedGuiPipeline(RenderPipelines.CROSSHAIR));
    }
}
