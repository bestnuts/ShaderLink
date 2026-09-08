package me.bestnuts.shaderlink.fabric.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

final class GeometryDepthSelectionTest {

    private final GeometryDepthAttachment captured = attachment(1);
    private final GeometryDepthAttachment output = attachment(2);
    private final GeometryDepthAttachment prepass = attachment(3);

    @Test
    void prefersCapturedDepth() {
        GeometryDepthChoice choice = GeometryDepthSelection.resolve(
                captured,
                output,
                prepass,
                GeometryDepthFallback.PREPASS
        );
        assertSame(captured, choice.attachment());
        assertEquals(GeometryDepthKind.CAPTURED, choice.kind());
    }

    @Test
    void usesOutputDepthWithoutExternalPipeline() {
        GeometryDepthChoice choice = GeometryDepthSelection.resolve(
                null,
                output,
                prepass,
                GeometryDepthFallback.OUTPUT
        );
        assertSame(output, choice.attachment());
        assertEquals(GeometryDepthKind.OUTPUT, choice.kind());
    }

    @Test
    void usesPrepassWhenExternalCaptureIsUnavailable() {
        GeometryDepthChoice choice = GeometryDepthSelection.resolve(
                null,
                output,
                prepass,
                GeometryDepthFallback.PREPASS
        );
        assertSame(prepass, choice.attachment());
        assertEquals(GeometryDepthKind.PREPASS, choice.kind());

        GeometryDepthChoice withoutPrepass = GeometryDepthSelection.resolve(
                null,
                output,
                null,
                GeometryDepthFallback.PREPASS
        );
        assertSame(output, withoutPrepass.attachment());
        assertEquals(GeometryDepthKind.OUTPUT, withoutPrepass.kind());
    }

    private GeometryDepthAttachment attachment(int texture) {
        return new GeometryDepthAttachment(
                texture,
                0,
                1920,
                1080,
                GeometryDepthConvention.REVERSED
        );
    }
}
