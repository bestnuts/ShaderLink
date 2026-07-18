package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.BlockRenderLayer;
import me.bestnuts.shaderlink.api.pipeline.ColorWriteMask;
import me.bestnuts.shaderlink.api.pipeline.DepthTest;
import me.bestnuts.shaderlink.api.pipeline.RenderState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockLayerSelectionTest {

    @Test
    void selectsIndividualLayersAndGroups() {
        RenderState state = new RenderState(
                DepthTest.LESS_EQUAL,
                false,
                false,
                ColorWriteMask.RGBA,
                Set.of(BlockRenderLayer.CUTOUT)
        );

        assertFalse(BlockLayerSelection.contains(state, ChunkSectionLayer.SOLID));
        assertTrue(BlockLayerSelection.contains(state, ChunkSectionLayer.CUTOUT));
        assertFalse(BlockLayerSelection.contains(state, ChunkSectionLayer.TRANSLUCENT));
        assertTrue(BlockLayerSelection.intersects(state, ChunkSectionLayerGroup.OPAQUE));
        assertFalse(BlockLayerSelection.intersects(state, ChunkSectionLayerGroup.TRANSLUCENT));
    }
}
