package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.BlockRenderLayer;
import me.bestnuts.shaderlink.api.pipeline.RenderState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;

import java.util.Arrays;
import java.util.Objects;

final class BlockLayerSelection {

    private BlockLayerSelection() {
    }

    static boolean contains(RenderState state, ChunkSectionLayer layer) {
        RenderState renderState = Objects.requireNonNull(state, "state");
        return renderState.blockLayers().contains(map(Objects.requireNonNull(layer, "layer")));
    }

    static boolean intersects(RenderState state, ChunkSectionLayerGroup group) {
        return Arrays.stream(Objects.requireNonNull(group, "group").layers())
                .anyMatch(layer -> contains(state, layer));
    }

    private static BlockRenderLayer map(ChunkSectionLayer layer) {
        return switch (layer) {
            case SOLID -> BlockRenderLayer.SOLID;
            case CUTOUT -> BlockRenderLayer.CUTOUT;
            case TRANSLUCENT -> BlockRenderLayer.TRANSLUCENT;
        };
    }
}
