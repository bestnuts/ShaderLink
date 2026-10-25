package me.bestnuts.shaderlink.fabric.render;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Values queued under a key and drained one key at a time, keys in the order they first appeared and
 * values in the order they were added.
 */
final class GroupedQueue<K, V> {

    private final Map<K, List<V>> groups = new LinkedHashMap<>();

    void add(K key, V value) {
        groups.computeIfAbsent(Objects.requireNonNull(key, "key"), ignored -> new ArrayList<>())
                .add(Objects.requireNonNull(value, "value"));
    }

    boolean isEmpty() {
        return groups.isEmpty();
    }

    /**
     * Hands every group to the consumer and empties the queue, even when the consumer throws.
     */
    void drain(BiConsumer<K, List<V>> consumer) {
        Objects.requireNonNull(consumer, "consumer");
        try {
            groups.forEach(consumer);
        } finally {
            groups.clear();
        }
    }

    void clear() {
        groups.clear();
    }
}
