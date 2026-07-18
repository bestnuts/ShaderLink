package me.bestnuts.shaderlink.fabric.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class GeometryDepthAttachmentTest {

    @Test
    void retainsValidatedAttachmentState() {
        GeometryDepthAttachment attachment = new GeometryDepthAttachment(
                7,
                0,
                1920,
                1080,
                GeometryDepthConvention.REVERSED
        );

        assertEquals(7, attachment.texture());
        assertEquals(1920, attachment.width());
        assertEquals(1080, attachment.height());
    }

    @Test
    void rejectsInvalidOpenGlAttachmentState() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new GeometryDepthAttachment(0, 0, 1920, 1080, GeometryDepthConvention.REVERSED)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> new GeometryDepthAttachment(7, -1, 1920, 1080, GeometryDepthConvention.REVERSED)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> new GeometryDepthAttachment(7, 0, 0, 1080, GeometryDepthConvention.REVERSED)
        );
    }
}
