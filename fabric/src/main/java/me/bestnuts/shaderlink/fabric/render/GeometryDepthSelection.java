package me.bestnuts.shaderlink.fabric.render;

import org.jspecify.annotations.Nullable;

import java.util.Objects;

final class GeometryDepthSelection {

    private GeometryDepthSelection() {
    }

    static GeometryDepthAttachment resolve(
            @Nullable GeometryDepthAttachment captured,
            GeometryDepthAttachment output,
            @Nullable GeometryDepthAttachment prepass,
            GeometryDepthFallback fallback
    ) {
        if (captured != null) {
            return captured;
        }
        GeometryDepthAttachment outputDepth = Objects.requireNonNull(output, "output");
        return Objects.requireNonNull(fallback, "fallback") == GeometryDepthFallback.PREPASS
                && prepass != null
                ? prepass
                : outputDepth;
    }
}
