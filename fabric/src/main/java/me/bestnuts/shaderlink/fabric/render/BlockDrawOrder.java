package me.bestnuts.shaderlink.fabric.render;

import net.minecraft.client.renderer.chunk.ChunkSectionLayer;

import java.util.List;
import java.util.Objects;

final class BlockDrawOrder {

    private BlockDrawOrder() {
    }

    static <T> List<T> order(ChunkSectionLayer layer, List<T> draws) {
        ChunkSectionLayer renderLayer = Objects.requireNonNull(layer, "layer");
        List<T> ordered = Objects.requireNonNull(draws, "draws");
        return renderLayer == ChunkSectionLayer.TRANSLUCENT ? ordered.reversed() : ordered;
    }
}
