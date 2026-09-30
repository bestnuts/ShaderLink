package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.backend.opengl.GlTextureView;
import com.mojang.blaze3d.pipeline.RenderTarget;

import java.util.Objects;

public record GeometryDepthAttachment(
        int texture,
        int mipLevel,
        int width,
        int height,
        GeometryDepthConvention convention
) {

    public GeometryDepthAttachment {
        if (texture <= 0) {
            throw new IllegalArgumentException("depth texture must be positive");
        }
        if (mipLevel < 0) {
            throw new IllegalArgumentException("depth texture mip level must not be negative");
        }
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("depth texture dimensions must be positive");
        }
        Objects.requireNonNull(convention, "convention");
    }

    public static GeometryDepthAttachment from(RenderTarget target) {
        RenderTarget renderTarget = Objects.requireNonNull(target, "target");
        if (!(renderTarget.getDepthTextureView() instanceof GlTextureView depth)) {
            throw new IllegalStateException("geometry depth texture is not backed by OpenGL");
        }
        return new GeometryDepthAttachment(
                depth.glId(),
                depth.fboMipLevel(),
                renderTarget.width,
                renderTarget.height,
                GeometryDepthConvention.REVERSED
        );
    }
}
