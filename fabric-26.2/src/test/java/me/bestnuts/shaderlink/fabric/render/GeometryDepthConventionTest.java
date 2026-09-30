package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.DepthTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class GeometryDepthConventionTest {

    @Test
    void preservesReversedDepthComparisons() {
        assertEquals(
                DepthTest.GREATER_EQUAL,
                GeometryDepthConvention.REVERSED.adapt(DepthTest.GREATER_EQUAL)
        );
    }

    @Test
    void adaptsReversedContractToStandardDepth() {
        assertEquals(
                DepthTest.LESS_EQUAL,
                GeometryDepthConvention.STANDARD.adapt(DepthTest.GREATER_EQUAL)
        );
        assertEquals(
                DepthTest.GREATER_EQUAL,
                GeometryDepthConvention.STANDARD.adapt(DepthTest.LESS_EQUAL)
        );
        assertEquals(
                DepthTest.ALWAYS,
                GeometryDepthConvention.STANDARD.adapt(DepthTest.ALWAYS)
        );
        assertEquals(0.0, GeometryDepthConvention.STANDARD.rangeNear());
        assertEquals(1.0, GeometryDepthConvention.STANDARD.rangeFar());
        assertEquals(0.0, GeometryDepthConvention.REVERSED.rangeNear());
        assertEquals(1.0, GeometryDepthConvention.REVERSED.rangeFar());
    }
}
