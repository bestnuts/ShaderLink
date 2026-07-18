package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.binding.PassBindings;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.Objects;

final class OpenGlPostCompositePassDevice implements FullscreenPassDevice {

    private final OpenGlRuntimeProgramCache programs = new OpenGlRuntimeProgramCache();
    private @Nullable OpenGlPostCompositeFramebuffers framebuffers;
    private int vertexArray;
    private boolean closed;

    @Override
    public void draw(CompiledRenderPass pass, RenderTarget output, PassBindings bindings) {
        RenderSystem.assertOnRenderThread();
        requireOpen();
        CompiledRenderPass renderPass = Objects.requireNonNull(pass, "pass");
        RenderTarget outputTarget = Objects.requireNonNull(output, "output");
        PassBindings passBindings = Objects.requireNonNull(bindings, "bindings");
        OpenGlRuntimeProgram program = programs.resolve(renderPass);
        OpenGlStateSnapshot state = OpenGlStateSnapshot.capture(
                program.samplers().size(),
                program.uniformBlocks().size()
        );

        try {
            resources().bindOutput(outputTarget);
            OpenGlRenderState.configureFullscreen(
                    renderPass.prepared().definition().blendMode(),
                    renderPass.prepared().definition().renderState().colorWrite()
            );
            GL20.glUseProgram(program.id());
            GL30.glBindVertexArray(vertexArray());
            OpenGlRuntimeBindings.bindTextures(program.samplers(), passBindings.textures());
            OpenGlRuntimeBindings.bindUniformBlocks(program.uniformBlocks(), passBindings.uniformBlocks());
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        } finally {
            state.restore();
        }
    }

    @Override
    public void copy(RenderTarget source, RenderTarget destination) {
        RenderSystem.assertOnRenderThread();
        requireOpen();
        OpenGlStateSnapshot state = OpenGlStateSnapshot.capture(0, 0);
        try {
            resources().copy(source, destination);
        } finally {
            state.restore();
        }
    }

    @Override
    public void reset() {
        RenderSystem.assertOnRenderThread();
        programs.reset();
    }

    private OpenGlPostCompositeFramebuffers resources() {
        if (framebuffers == null) {
            framebuffers = new OpenGlPostCompositeFramebuffers();
        }
        vertexArray();
        return framebuffers;
    }

    private int vertexArray() {
        if (vertexArray == 0) {
            vertexArray = GL30.glGenVertexArrays();
        }
        return vertexArray;
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("OpenGL post-composite device is closed");
        }
    }

    @Override
    public void close() {
        if (!closed) {
            RenderSystem.assertOnRenderThread();
            closed = true;
            programs.close();
            if (framebuffers != null) {
                framebuffers.close();
                framebuffers = null;
            }
            if (vertexArray != 0) {
                GL30.glDeleteVertexArrays(vertexArray);
                vertexArray = 0;
            }
        }
    }
}
