package me.bestnuts.shaderlink.fabric.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class AvatarDepthOccluderBiasTest {

    @Test
    void pushesReversedOccluderAwayFromCamera() {
        assertTrue(OpenGlGeometryReplayDevice.occluderOffsetFactor(GeometryDepthConvention.REVERSED) < 0.0f);
        assertTrue(OpenGlGeometryReplayDevice.occluderOffsetUnits(GeometryDepthConvention.REVERSED) < 0.0f);
    }

    @Test
    void pushesStandardOccluderAwayFromCamera() {
        assertTrue(OpenGlGeometryReplayDevice.occluderOffsetFactor(GeometryDepthConvention.STANDARD) > 0.0f);
        assertTrue(OpenGlGeometryReplayDevice.occluderOffsetUnits(GeometryDepthConvention.STANDARD) > 0.0f);
    }

    @Test
    void opposesTheBiasAppliedToReplayedGeometry() {
        assertEquals(
                -1.0f,
                OpenGlGeometryReplayDevice.occluderOffsetFactor(GeometryDepthConvention.REVERSED)
                        / Math.abs(OpenGlGeometryReplayDevice.occluderOffsetFactor(GeometryDepthConvention.STANDARD))
        );
    }
}
