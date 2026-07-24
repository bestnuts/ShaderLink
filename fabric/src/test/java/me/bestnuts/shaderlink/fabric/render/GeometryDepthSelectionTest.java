package me.bestnuts.shaderlink.fabric.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;

final class GeometryDepthSelectionTest {

    private final GeometryDepthAttachment captured = attachment(1);
    private final GeometryDepthAttachment output = attachment(2);
    private final GeometryDepthAttachment prepass = attachment(3);

    @Test
    void prefersCapturedDepth() {
        assertSame(
                captured,
                GeometryDepthSelection.resolve(
                        captured,
                        output,
                        prepass,
                        GeometryDepthFallback.PREPASS
                )
        );
    }

    @Test
    void usesOutputDepthWithoutExternalPipeline() {
        assertSame(
                output,
                GeometryDepthSelection.resolve(
                        null,
                        output,
                        prepass,
                        GeometryDepthFallback.OUTPUT
                )
        );
    }

    @Test
    void usesPrepassWhenExternalCaptureIsUnavailable() {
        assertSame(
                prepass,
                GeometryDepthSelection.resolve(
                        null,
                        output,
                        prepass,
                        GeometryDepthFallback.PREPASS
                )
        );
        assertSame(
                output,
                GeometryDepthSelection.resolve(
                        null,
                        output,
                        null,
                        GeometryDepthFallback.PREPASS
                )
        );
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
