package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.binding.PassBindings;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;
import org.jspecify.annotations.Nullable;

import java.nio.IntBuffer;
import java.util.Objects;

final class OpenGlGeometryReplayDevice implements AutoCloseable {

    private final OpenGlRuntimeProgramCache programs = new OpenGlRuntimeProgramCache();
    private @Nullable OpenGlPostCompositeFramebuffers framebuffers;
    private int vertexArray;
    private int vertexBuffer;
    private int indexBuffer;
    private int indexCapacity;
    private int highestAttributeLocation = -1;
    private boolean closed;

    void draw(
            CompiledRenderPass pass,
            MeshData mesh,
            RenderTarget output,
            GeometryDepthAttachment depth,
            PassBindings bindings
    ) {
        RenderSystem.assertOnRenderThread();
        requireOpen();
        CompiledRenderPass renderPass = Objects.requireNonNull(pass, "pass");
        MeshData geometry = Objects.requireNonNull(mesh, "mesh");
        MeshData.DrawState drawState = geometry.drawState();
        int vertexCount = drawState.vertexCount();
        if (vertexCount == 0) {
            return;
        }
        if (vertexCount % 4 != 0) {
            throw new IllegalArgumentException("entity replay vertex count must be divisible by four");
        }

        OpenGlRuntimeProgram program = programs.resolve(renderPass);
        OpenGlStateSnapshot state = OpenGlStateSnapshot.capture(
                program.samplers().size(),
                program.uniformBlocks().size()
        );
        try {
            framebuffers().bindGeometryOutput(
                    Objects.requireNonNull(output, "output"),
                    Objects.requireNonNull(depth, "depth")
            );
            OpenGlRenderState.configureGeometry(
                    renderPass.prepared().definition().blendMode(),
                    renderPass.prepared().definition().renderState(),
                    depth.convention()
            );
            GL20.glUseProgram(program.id());
            bindGeometry(geometry, program.id());
            OpenGlRuntimeBindings.bindTextures(program.samplers(), bindings.textures());
            OpenGlRuntimeBindings.bindUniformBlocks(program.uniformBlocks(), bindings.uniformBlocks());
            int indexCount = vertexCount / 4 * 6;
            ensureIndices(vertexCount);
            GL11.glDrawElements(GL11.GL_TRIANGLES, indexCount, GL11.GL_UNSIGNED_INT, 0L);
        } finally {
            state.restore();
        }
    }

    void reset() {
        RenderSystem.assertOnRenderThread();
        programs.reset();
    }

    private void bindGeometry(MeshData mesh, int program) {
        ensureBuffers();
        GL30.glBindVertexArray(vertexArray);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vertexBuffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, mesh.vertexBuffer().duplicate(), GL15.GL_STREAM_DRAW);
        OpenGlVertexFormat.disableThrough(highestAttributeLocation);
        highestAttributeLocation = OpenGlVertexFormat.bind(program, mesh.drawState().format());
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, indexBuffer);
    }

    private void ensureIndices(int vertexCount) {
        if (vertexCount <= indexCapacity) {
            return;
        }
        int capacity = Math.max(vertexCount, Math.max(256, indexCapacity * 2));
        capacity = (capacity + 3) / 4 * 4;
        IntBuffer indices = MemoryUtil.memAllocInt(capacity / 4 * 6);
        try {
            for (int vertex = 0; vertex < capacity; vertex += 4) {
                indices.put(vertex).put(vertex + 1).put(vertex + 2);
                indices.put(vertex + 2).put(vertex + 3).put(vertex);
            }
            indices.flip();
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, indexBuffer);
            GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, indices, GL15.GL_STATIC_DRAW);
            indexCapacity = capacity;
        } finally {
            MemoryUtil.memFree(indices);
        }
    }

    private void ensureBuffers() {
        if (vertexArray == 0) {
            vertexArray = GL30.glGenVertexArrays();
            vertexBuffer = GL15.glGenBuffers();
            indexBuffer = GL15.glGenBuffers();
        }
    }

    private OpenGlPostCompositeFramebuffers framebuffers() {
        if (framebuffers == null) {
            framebuffers = new OpenGlPostCompositeFramebuffers();
        }
        return framebuffers;
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("OpenGL geometry replay device is closed");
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
            if (vertexBuffer != 0) {
                GL15.glDeleteBuffers(vertexBuffer);
                GL15.glDeleteBuffers(indexBuffer);
                GL30.glDeleteVertexArrays(vertexArray);
            }
            vertexArray = 0;
            vertexBuffer = 0;
            indexBuffer = 0;
            indexCapacity = 0;
            highestAttributeLocation = -1;
        }
    }
}
