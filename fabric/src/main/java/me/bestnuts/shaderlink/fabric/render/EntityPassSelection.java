package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import me.bestnuts.shaderlink.api.pipeline.ItemPositionYAbove;
import me.bestnuts.shaderlink.api.pipeline.ItemPositionYBelow;
import me.bestnuts.shaderlink.api.pipeline.ItemRenderMode;
import me.bestnuts.shaderlink.api.pipeline.ItemSelector;
import me.bestnuts.shaderlink.api.pipeline.ItemSelectorGroup;
import me.bestnuts.shaderlink.api.pipeline.ItemVertexColor;

import java.util.List;
import java.util.Objects;

/**
 * Chooses the entity passes that apply to one submitted model.
 *
 * <p>A model is submitted before its vertices exist, so position selectors read the y of the model's
 * origin after the pose, and vertex_color reads the tint the model is submitted with.
 */
final class EntityPassSelection {

    private final List<ScheduledRenderPass> passes;
    private final boolean unfiltered;

    EntityPassSelection(List<ScheduledRenderPass> passes) {
        this.passes = List.copyOf(Objects.requireNonNull(passes, "passes"));
        this.unfiltered = this.passes.stream()
                .allMatch(scheduled -> scheduled.pass().prepared().definition().itemSelectors().isEmpty());
    }

    List<ScheduledRenderPass> matching(PoseStack poseStack, int color) {
        if (unfiltered) {
            return passes;
        }
        float originY = Objects.requireNonNull(poseStack, "poseStack").last().pose().m31();
        return passes.stream()
                .filter(scheduled -> matches(scheduled.pass().prepared().definition().itemSelectors(), originY, color))
                .toList();
    }

    static boolean replaces(List<ScheduledRenderPass> matching) {
        return matching.stream().anyMatch(scheduled ->
                scheduled.pass().prepared().definition().itemRenderMode() == ItemRenderMode.REPLACE);
    }

    /** Selectors in a list match when any of them does, like the item selectors. */
    static boolean matches(List<ItemSelector> selectors, float originY, int color) {
        return selectors.isEmpty() || selectors.stream().anyMatch(selector -> matches(selector, originY, color));
    }

    private static boolean matches(ItemSelector selector, float originY, int color) {
        return switch (selector) {
            case ItemSelectorGroup group -> group.matches(child -> matches(child, originY, color));
            case ItemVertexColor vertexColor -> vertexColor.matches(color);
            case ItemPositionYBelow below -> originY < below.value();
            case ItemPositionYAbove above -> originY > above.value();
            default -> throw new IllegalArgumentException("ENTITY selectors do not support " + selector);
        };
    }
}
