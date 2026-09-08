package me.bestnuts.shaderlink.fabric.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class AvatarDepthRedrawTest {

    @Test
    void leavesCapturedHostDepthAlone() {
        assertFalse(PostCompositeGeometryRenderer.redrawsAvatarDepth(GeometryDepthKind.CAPTURED));
    }

    @Test
    void redrawsTheAvatarWhenNoHostDepthWasCaptured() {
        assertTrue(PostCompositeGeometryRenderer.redrawsAvatarDepth(GeometryDepthKind.PREPASS));
        assertTrue(PostCompositeGeometryRenderer.redrawsAvatarDepth(GeometryDepthKind.OUTPUT));
    }
}
