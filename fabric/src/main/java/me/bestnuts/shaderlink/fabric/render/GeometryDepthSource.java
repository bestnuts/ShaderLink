package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import org.jspecify.annotations.Nullable;

public interface GeometryDepthSource extends AutoCloseable {

    default void beginFrame() {
    }

    default void capture(RenderTarget output) {
    }

    @Nullable GeometryDepthAttachment resolve(RenderTarget output);

    default GeometryDepthFallback fallback() {
        return GeometryDepthFallback.OUTPUT;
    }

    @Override
    default void close() {
    }

    static GeometryDepthSource unavailable() {
        return new GeometryDepthSource() {
            @Override
            public @Nullable GeometryDepthAttachment resolve(RenderTarget output) {
                return null;
            }
        };
    }
}
