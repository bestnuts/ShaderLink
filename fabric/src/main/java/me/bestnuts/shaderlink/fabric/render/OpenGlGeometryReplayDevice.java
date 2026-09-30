package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.binding.PassBindings;
import me.bestnuts.shaderlink.fabric.binding.TextureBinding;
import me.bestnuts.shaderlink.api.pipeline.ItemRenderMode;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;
import org.jspecify.annotations.Nullable;

import java.nio.IntBuffer;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class OpenGlGeometryReplayDevice implements AutoCloseable {

    private static final String DEPTH_VERTEX_SHADER = """
            #version 330
            layout(std140) uniform DynamicTransforms {
                mat4 ModelViewMat;
                mat4 TextureMat;
                vec4 ColorModulator;
                vec3 ModelOffset;
            };
            layout(std140) uniform Projection {
                mat4 ProjMat;
            };
            in vec3 Position;
            in vec2 UV0;
            out vec2 texCoord;
            void main() {
                gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
                texCoord = UV0;
            }
            """;
    private static final String DEPTH_FRAGMENT_SHADER = """
            #version 330
            in vec2 texCoord;
            void main() {}
            """;
    private static final String CUTOUT_DEPTH_FRAGMENT_SHADER = """
            #version 330
            uniform sampler2D Sampler0;
            in vec2 texCoord;
            void main() {
                if (texture(Sampler0, texCoord).a < 0.1) discard;
            }
            """;

    private final OpenGlRuntimeProgramCache programs = new OpenGlRuntimeProgramCache();
    private @Nullable OpenGlPostCompositeFramebuffers framebuffers;
    private @Nullable OpenGlRuntimeProgram depthProgram;
    private @Nullable OpenGlRuntimeProgram cutoutDepthProgram;
    private int vertexArray;
    private int vertexBuffer;
    private int indexBuffer;
    private int indexCapacity;
    private boolean lineIndices;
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
            throw new IllegalArgumentException("geometry replay vertex count must be divisible by four");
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
                    depth.convention(),
                    biasesReplayedGeometry(
                            renderPass.prepared().definition().type(),
                            renderPass.prepared().definition().itemRenderMode()
                    )
            );
            GL20.glUseProgram(program.id());
            bindGeometry(geometry, program.id());
            OpenGlRuntimeBindings.bindTextures(program.samplers(), bindings.textures());
            OpenGlRuntimeBindings.bindUniformBlocks(program.uniformBlocks(), bindings.uniformBlocks());
            int indexCount = vertexCount / 4 * 6;
            ensureIndices(vertexCount, drawState.primitiveTopology() == PrimitiveTopology.LINES);
            GL11.glDrawElements(GL11.GL_TRIANGLES, indexCount, GL11.GL_UNSIGNED_INT, 0L);
        } finally {
            state.restore();
        }
    }

    void drawDepth(MeshData mesh, GeometryDepthAttachment depth, GeometryReplayState replayState) {
        RenderSystem.assertOnRenderThread();
        requireOpen();
        MeshData geometry = Objects.requireNonNull(mesh, "mesh");
        MeshData.DrawState drawState = geometry.drawState();
        int vertexCount = drawState.vertexCount();
        if (vertexCount == 0) return;

        PreparedRenderType.Texture texture = replayState.textures().stream()
                .filter(binding -> binding.name().equals("Sampler0"))
                .findFirst()
                .orElse(null);
        OpenGlRuntimeProgram program = texture == null ? depthProgram() : cutoutDepthProgram();
        OpenGlStateSnapshot state = OpenGlStateSnapshot.capture(program.samplers().size(), 2);
        try {
            framebuffers().bindDepthOutput(depth);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthRange(depth.convention().rangeNear(), depth.convention().rangeFar());
            GL11.glDepthFunc(depth.convention() == GeometryDepthConvention.STANDARD ? GL11.GL_LEQUAL : GL11.GL_GEQUAL);
            GL11.glDepthMask(true);
            GL11.glColorMask(false, false, false, false);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(
                    occluderOffsetFactor(depth.convention()),
                    occluderOffsetUnits(depth.convention())
            );
            GL20.glUseProgram(program.id());
            bindGeometry(geometry, program.id());
            if (texture != null) {
                OpenGlRuntimeBindings.bindTextures(
                        program.samplers(),
                        Map.of("Sampler0", new TextureBinding(texture.textureView(), texture.sampler()))
                );
            }
            OpenGlRuntimeBindings.bindUniformBlocks(
                    program.uniformBlocks(),
                    Map.of(
                            "DynamicTransforms", replayState.dynamicTransforms(),
                            "Projection", replayState.projection()
                    )
            );
            ensureIndices(vertexCount, false);
            GL11.glDrawElements(GL11.GL_TRIANGLES, vertexCount / 4 * 6, GL11.GL_UNSIGNED_INT, 0L);
        } finally {
            GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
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

    private void ensureIndices(int vertexCount, boolean lines) {
        if (vertexCount <= indexCapacity && lineIndices == lines) {
            return;
        }
        int capacity = Math.max(vertexCount, Math.max(256, vertexCount > indexCapacity ? indexCapacity * 2 : indexCapacity));
        capacity = (capacity + 3) / 4 * 4;
        IntBuffer indices = MemoryUtil.memAllocInt(capacity / 4 * 6);
        try {
            writeIndices(indices, capacity, lines);
            indices.flip();
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, indexBuffer);
            GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, indices, GL15.GL_STATIC_DRAW);
            indexCapacity = capacity;
            lineIndices = lines;
        } finally {
            MemoryUtil.memFree(indices);
        }
    }

    static void writeIndices(IntBuffer indices, int vertexCount, boolean lines) {
        for (int vertex = 0; vertex < vertexCount; vertex += 4) {
            indices.put(vertex).put(vertex + 1).put(vertex + 2);
            if (lines) indices.put(vertex + 3).put(vertex + 2).put(vertex + 1);
            else indices.put(vertex + 2).put(vertex + 3).put(vertex);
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

    /**
     * A replaced item pass omits the original submission, so it has nothing to fight in the depth
     * buffer and must not be pulled towards the camera. Every other replayed pass draws alongside
     * geometry that is already in the depth buffer and is biased away from it.
     */
    static boolean biasesReplayedGeometry(RenderPassType type, ItemRenderMode itemRenderMode) {
        Objects.requireNonNull(type, "type");
        return type != RenderPassType.ITEM
                || Objects.requireNonNull(itemRenderMode, "itemRenderMode") != ItemRenderMode.REPLACE;
    }

    static float occluderOffsetFactor(GeometryDepthConvention convention) {
        return Objects.requireNonNull(convention, "convention") == GeometryDepthConvention.STANDARD
                ? 1.0f
                : -1.0f;
    }

    static float occluderOffsetUnits(GeometryDepthConvention convention) {
        return Objects.requireNonNull(convention, "convention") == GeometryDepthConvention.STANDARD
                ? 16.0f
                : -16.0f;
    }

    private OpenGlRuntimeProgram depthProgram() {
        if (depthProgram == null) {
            depthProgram = OpenGlRuntimeProgram.compile(
                    DEPTH_VERTEX_SHADER,
                    DEPTH_FRAGMENT_SHADER,
                    List.of(),
                    List.of("DynamicTransforms", "Projection"),
                    "avatar depth"
            );
        }
        return depthProgram;
    }

    private OpenGlRuntimeProgram cutoutDepthProgram() {
        if (cutoutDepthProgram == null) {
            cutoutDepthProgram = OpenGlRuntimeProgram.compile(
                    DEPTH_VERTEX_SHADER,
                    CUTOUT_DEPTH_FRAGMENT_SHADER,
                    List.of("Sampler0"),
                    List.of("DynamicTransforms", "Projection"),
                    "avatar depth cutout"
            );
        }
        return cutoutDepthProgram;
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
            if (depthProgram != null) {
                depthProgram.close();
                depthProgram = null;
            }
            if (cutoutDepthProgram != null) {
                cutoutDepthProgram.close();
                cutoutDepthProgram = null;
            }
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
