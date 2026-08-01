package me.bestnuts.shaderlink.fabric.render;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class IdentityReferenceTest {

    @Test
    void matchesReferencesToSameInstance() {
        Object value = new Object();

        assertEquals(IdentityReference.of(value), IdentityReference.of(value));
        assertSame(value, IdentityReference.of(value).value());
    }

    @Test
    void separatesEqualValuesWithDifferentIdentity() {
        String first = new String("pose");
        String second = new String("pose");

        assertEquals(first, second);
        assertNotEquals(IdentityReference.of(first), IdentityReference.of(second));
    }

    @Test
    void groupsOnlyRepeatedInstancesInMaps() {
        Object first = new Object();
        Object second = new Object();
        Map<IdentityReference<Object>, Integer> batches = new HashMap<>();

        batches.merge(IdentityReference.of(first), 1, Integer::sum);
        batches.merge(IdentityReference.of(first), 1, Integer::sum);
        batches.merge(IdentityReference.of(second), 1, Integer::sum);

        assertEquals(2, batches.size());
        assertEquals(2, batches.get(IdentityReference.of(first)));
        assertEquals(1, batches.get(IdentityReference.of(second)));
    }
}
