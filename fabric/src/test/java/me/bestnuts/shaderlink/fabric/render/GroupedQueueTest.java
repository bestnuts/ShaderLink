package me.bestnuts.shaderlink.fabric.render;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GroupedQueueTest {

    @Test
    void drainsKeysInFirstSeenOrderAndKeepsValueOrder() {
        GroupedQueue<String, Integer> queue = new GroupedQueue<>();
        queue.add("custom", 1);
        queue.add("overlay", 2);
        queue.add("custom", 3);
        queue.add("overlay", 4);
        queue.add("custom", 5);
        List<String> drained = new ArrayList<>();

        queue.drain((key, values) -> drained.add(key + values));

        assertEquals(List.of("custom[1, 3, 5]", "overlay[2, 4]"), drained);
        assertTrue(queue.isEmpty());
    }

    @Test
    void emptiesTheQueueWhenTheConsumerFails() {
        GroupedQueue<String, Integer> queue = new GroupedQueue<>();
        queue.add("custom", 1);

        assertThrows(IllegalStateException.class, () -> queue.drain((key, values) -> {
            throw new IllegalStateException("draw failed");
        }));

        assertTrue(queue.isEmpty());
    }

    @Test
    void clearsPendingValues() {
        GroupedQueue<String, Integer> queue = new GroupedQueue<>();
        queue.add("custom", 1);

        queue.clear();

        assertTrue(queue.isEmpty());
    }
}
