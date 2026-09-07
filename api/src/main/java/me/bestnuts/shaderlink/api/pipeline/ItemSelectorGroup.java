package me.bestnuts.shaderlink.api.pipeline;

import java.util.List;
import java.util.function.Predicate;

public record ItemSelectorGroup(boolean all, List<ItemSelector> selectors) implements ItemSelector {

    public ItemSelectorGroup {
        selectors = List.copyOf(selectors);
        if (selectors.isEmpty()) throw new IllegalArgumentException("selector group must not be empty");
    }

    public boolean matches(Predicate<ItemSelector> matcher) {
        return all ? selectors.stream().allMatch(matcher) : selectors.stream().anyMatch(matcher);
    }
}
