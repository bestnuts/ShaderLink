package me.bestnuts.shaderlink.fabric.render;

import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BlockDrawOrderTest {

    @Test
    void preservesOpaqueOrderAndReversesTranslucentOrder() {
        List<String> draws = List.of("near", "middle", "far");

        assertEquals(draws, BlockDrawOrder.order(ChunkSectionLayer.SOLID, draws));
        assertEquals(draws, BlockDrawOrder.order(ChunkSectionLayer.CUTOUT, draws));
        assertEquals(
                List.of("far", "middle", "near"),
                BlockDrawOrder.order(ChunkSectionLayer.TRANSLUCENT, draws)
        );
    }
}
