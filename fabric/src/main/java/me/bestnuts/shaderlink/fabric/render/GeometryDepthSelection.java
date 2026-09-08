package me.bestnuts.shaderlink.fabric.render;

import org.jspecify.annotations.Nullable;

import java.util.Objects;

final class GeometryDepthSelection {

    private GeometryDepthSelection() {
    }

    static GeometryDepthChoice resolve(
            @Nullable GeometryDepthAttachment captured,
            GeometryDepthAttachment output,
            @Nullable GeometryDepthAttachment prepass,
            GeometryDepthFallback fallback
    ) {
        if (captured != null) {
            return new GeometryDepthChoice(captured, GeometryDepthKind.CAPTURED);
        }
        GeometryDepthAttachment outputDepth = Objects.requireNonNull(output, "output");
        if (Objects.requireNonNull(fallback, "fallback") == GeometryDepthFallback.PREPASS && prepass != null) {
            return new GeometryDepthChoice(prepass, GeometryDepthKind.PREPASS);
        }
        return new GeometryDepthChoice(outputDepth, GeometryDepthKind.OUTPUT);
    }
}
