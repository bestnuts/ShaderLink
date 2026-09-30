package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.backend.opengl.GlTextureView;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.Objects;

final class OpenGlPostCompositeFramebuffers implements AutoCloseable {

    private final int renderFramebuffer = GL30.glGenFramebuffers();
    private final int readFramebuffer = GL30.glGenFramebuffers();
    private final int copyFramebuffer = GL30.glGenFramebuffers();
    private boolean closed;

    void bindOutput(RenderTarget target) {
        RenderTarget output = Objects.requireNonNull(target, "target");
        GlTextureView color = texture(output.getColorTextureView(), "output color texture");
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, renderFramebuffer);
        attach(GL30.GL_DRAW_FRAMEBUFFER, color);
        GL30.glFramebufferTexture2D(
                GL30.GL_DRAW_FRAMEBUFFER,
                GL30.GL_DEPTH_ATTACHMENT,
                GL11.GL_TEXTURE_2D,
                0,
                0
        );
        GL11.glDrawBuffer(GL30.GL_COLOR_ATTACHMENT0);
        requireComplete(GL30.GL_DRAW_FRAMEBUFFER, "render");
        GL11.glViewport(0, 0, output.width, output.height);
    }

    void bindGeometryOutput(RenderTarget target, GeometryDepthAttachment depth) {
        RenderTarget output = Objects.requireNonNull(target, "target");
        GeometryDepthAttachment depthOutput = Objects.requireNonNull(depth, "depth");
        if (output.width != depthOutput.width() || output.height != depthOutput.height()) {
            throw new IllegalArgumentException("geometry color and depth dimensions must match");
        }
        GlTextureView color = texture(output.getColorTextureView(), "output color texture");
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, renderFramebuffer);
        attach(GL30.GL_DRAW_FRAMEBUFFER, color);
        GL30.glFramebufferTexture2D(
                GL30.GL_DRAW_FRAMEBUFFER,
                GL30.GL_DEPTH_ATTACHMENT,
                GL11.GL_TEXTURE_2D,
                depthOutput.texture(),
                depthOutput.mipLevel()
        );
        GL11.glDrawBuffer(GL30.GL_COLOR_ATTACHMENT0);
        requireComplete(GL30.GL_DRAW_FRAMEBUFFER, "geometry render");
        GL11.glViewport(0, 0, output.width, output.height);
    }

    void bindDepthOutput(GeometryDepthAttachment depth) {
        GeometryDepthAttachment output = Objects.requireNonNull(depth, "depth");
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, renderFramebuffer);
        GL30.glFramebufferTexture2D(
                GL30.GL_DRAW_FRAMEBUFFER,
                GL30.GL_COLOR_ATTACHMENT0,
                GL11.GL_TEXTURE_2D,
                0,
                0
        );
        GL30.glFramebufferTexture2D(
                GL30.GL_DRAW_FRAMEBUFFER,
                GL30.GL_DEPTH_ATTACHMENT,
                GL11.GL_TEXTURE_2D,
                output.texture(),
                output.mipLevel()
        );
        GL11.glDrawBuffer(GL11.GL_NONE);
        requireComplete(GL30.GL_DRAW_FRAMEBUFFER, "depth render");
        GL11.glViewport(0, 0, output.width(), output.height());
    }

    void copy(RenderTarget source, RenderTarget destination) {
        RenderTarget input = Objects.requireNonNull(source, "source");
        RenderTarget output = Objects.requireNonNull(destination, "destination");
        if (input.width != output.width || input.height != output.height) {
            throw new IllegalArgumentException("render target dimensions must match");
        }

        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFramebuffer);
        attach(GL30.GL_READ_FRAMEBUFFER, texture(input.getColorTextureView(), "source color texture"));
        GL11.glReadBuffer(GL30.GL_COLOR_ATTACHMENT0);
        requireComplete(GL30.GL_READ_FRAMEBUFFER, "copy source");

        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copyFramebuffer);
        attach(GL30.GL_DRAW_FRAMEBUFFER, texture(output.getColorTextureView(), "destination color texture"));
        GL11.glDrawBuffer(GL30.GL_COLOR_ATTACHMENT0);
        requireComplete(GL30.GL_DRAW_FRAMEBUFFER, "copy destination");

        GL30.glBlitFramebuffer(
                0,
                0,
                input.width,
                input.height,
                0,
                0,
                output.width,
                output.height,
                GL11.GL_COLOR_BUFFER_BIT,
                GL11.GL_NEAREST
        );
    }

    private void attach(int target, GlTextureView texture) {
        requireOpen();
        GL30.glFramebufferTexture2D(
                target,
                GL30.GL_COLOR_ATTACHMENT0,
                GL11.GL_TEXTURE_2D,
                texture.glId(),
                texture.fboMipLevel()
        );
    }

    private GlTextureView texture(GpuTextureView texture, String name) {
        GpuTextureView view = Objects.requireNonNull(texture, name);
        if (view instanceof GlTextureView glTexture) {
            return glTexture;
        }
        throw new IllegalStateException(name + " is not backed by OpenGL");
    }

    private void requireComplete(int target, String operation) {
        int status = GL30.glCheckFramebufferStatus(target);
        if (status != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException(
                    "OpenGL " + operation + " framebuffer is incomplete: 0x" + Integer.toHexString(status)
            );
        }
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("OpenGL post-composite framebuffers are closed");
        }
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            GL30.glDeleteFramebuffers(renderFramebuffer);
            GL30.glDeleteFramebuffers(readFramebuffer);
            GL30.glDeleteFramebuffers(copyFramebuffer);
        }
    }
}
