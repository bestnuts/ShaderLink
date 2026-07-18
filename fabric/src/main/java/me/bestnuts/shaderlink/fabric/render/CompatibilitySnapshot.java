package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

public record CompatibilitySnapshot(
        boolean sodiumLoaded,
        boolean irisLoaded,
        Map<RenderPassType, Integer> scheduledPasses,
        Set<RenderPassType> observedExecutions,
        Set<ItemDisplayContext> observedItemContexts,
        Set<ItemDisplayContext> skippedItemContexts,
        Map<RenderPassType, String> skippedPasses,
        Map<RenderPassType, String> failedPasses
) {

    public CompatibilitySnapshot {
        scheduledPasses = Map.copyOf(Objects.requireNonNull(scheduledPasses, "scheduledPasses"));
        observedExecutions = Set.copyOf(Objects.requireNonNull(observedExecutions, "observedExecutions"));
        observedItemContexts = Set.copyOf(Objects.requireNonNull(observedItemContexts, "observedItemContexts"));
        skippedItemContexts = Set.copyOf(Objects.requireNonNull(skippedItemContexts, "skippedItemContexts"));
        skippedPasses = Map.copyOf(Objects.requireNonNull(skippedPasses, "skippedPasses"));
        failedPasses = Map.copyOf(Objects.requireNonNull(failedPasses, "failedPasses"));
    }
}
