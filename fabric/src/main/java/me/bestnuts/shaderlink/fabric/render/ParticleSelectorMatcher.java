package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.ItemSelector;
import me.bestnuts.shaderlink.api.pipeline.ItemSelectorGroup;
import me.bestnuts.shaderlink.api.pipeline.ItemVertexColor;

import java.util.List;
import java.util.Objects;

/** Matches a particle's vertex color against the vertex_color selectors a PARTICLE pass may declare. */
final class ParticleSelectorMatcher {

    private ParticleSelectorMatcher() {
    }

    /** A pass without selectors applies to every particle. */
    static boolean matches(List<ItemSelector> selectors, int color) {
        List<ItemSelector> values = Objects.requireNonNull(selectors, "selectors");
        return values.isEmpty() || values.stream().anyMatch(selector -> matches(selector, color));
    }

    private static boolean matches(ItemSelector selector, int color) {
        return switch (selector) {
            case ItemVertexColor vertexColor -> vertexColor.matches(color);
            case ItemSelectorGroup group -> group.matches(child -> matches(child, color));
            default -> throw new IllegalArgumentException("PARTICLE selectors only support vertex_color");
        };
    }
}
