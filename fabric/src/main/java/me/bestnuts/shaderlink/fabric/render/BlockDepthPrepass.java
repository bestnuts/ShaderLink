package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.IndexType;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.opengl.GlTextureView;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;

public final class BlockDepthPrepass implements AutoCloseable {

    private static final Logger LOGGER = LoggerFactory.getLogger(BlockDepthPrepass.class);
    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("shaderlink", "block_depth_prepass"))
            .withVertexShader(Identifier.fromNamespaceAndPath("shaderlink", "core/block_depth_prepass"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("shaderlink", "core/block_depth_prepass"))
            .withVertexBinding(0, DefaultVertexFormat.BLOCK)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false)
            .withColorTargetState(new ColorTargetState(
                    Optional.empty(),
                    GpuFormat.RGBA8_UNORM,
                    ColorTargetState.WRITE_NONE
            ))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true))
            .withBindGroupLayout(BindGroupLayout.builder()
                    .withSampler("Sampler0")
                    .withUniform("Globals", UniformType.UNIFORM_BUFFER)
                    .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                    .withUniform("ChunkSection", UniformType.UNIFORM_BUFFER)
                    .build())
            .build();

    private @Nullable ChunkSectionsToRender sections;
    private @Nullable GpuBufferSlice projection;
    private @Nullable TextureTarget target;
    private int clearFramebuffer;
    private boolean prepared;
    private boolean failed;
    private boolean closed;

    public void capture(ChunkSectionsToRender chunkSections, GpuBufferSlice projectionBuffer) {
        requireOpen();
        sections = Objects.requireNonNull(chunkSections, "chunkSections");
        projection = Objects.requireNonNull(projectionBuffer, "projectionBuffer");
    }

    public void prepare(RenderTarget output) {
        RenderSystem.assertOnRenderThread();
        requireOpen();
        if (failed || sections == null || projection == null) {
            return;
        }
        if (!hasOpaqueDraws(sections)) {
            prepared = false;
            return;
        }
        try {
            RenderTarget destination = prepareTarget(Objects.requireNonNull(output, "output"));
            clear(destination);
            draw(destination, sections, projection);
            prepared = true;
        } catch (RuntimeException exception) {
            failed = true;
            prepared = false;
            LOGGER.error(
                    "ShaderLink block depth prepass failed and was disabled until the next resource reload",
                    exception
            );
        }
    }

    public @Nullable RenderTarget preparedTarget(RenderTarget output) {
        requireOpen();
        TextureTarget current = target;
        if (!prepared || current == null || current.width != output.width || current.height != output.height) {
            return null;
        }
        return current;
    }

    public void endFrame() {
        requireOpen();
        sections = null;
        projection = null;
        prepared = false;
    }

    public void reset() {
        requireOpen();
        sections = null;
        projection = null;
        failed = false;
        prepared = false;
    }

    private RenderTarget prepareTarget(RenderTarget output) {
        TextureTarget current = target;
        if (current == null) {
            current = new TextureTarget(
                    "ShaderLink block depth prepass",
                    output.width,
                    output.height,
                    true,
                    GpuFormat.RGBA8_UNORM
            );
            target = current;
        } else if (current.width != output.width || current.height != output.height) {
            current.resize(output.width, output.height);
        }
        return current;
    }

    private void clear(RenderTarget destination) {
        GlTextureView depth = requireGlTexture(
                destination.getDepthTextureView(),
                "depth prepass depth texture"
        );
        int drawFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int readFramebuffer = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        float clearDepth = GL11.glGetFloat(GL11.GL_DEPTH_CLEAR_VALUE);

        try {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, clearFramebuffer());
            GL30.glFramebufferTexture2D(
                    GL30.GL_FRAMEBUFFER,
                    GL30.GL_DEPTH_ATTACHMENT,
                    GL11.GL_TEXTURE_2D,
                    depth.glId(),
                    depth.fboMipLevel()
            );
            GL11.glDrawBuffer(GL11.GL_NONE);
            GL11.glReadBuffer(GL11.GL_NONE);
            requireCompleteClearFramebuffer();
            GL11.glDepthMask(true);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glClearDepth(0.0);
            GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
        } finally {
            GL11.glClearDepth(clearDepth);
            GL11.glDepthMask(depthMask);
            if (scissor) {
                GL11.glEnable(GL11.GL_SCISSOR_TEST);
            } else {
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
            }
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawFramebuffer);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFramebuffer);
        }
    }

    private int clearFramebuffer() {
        if (clearFramebuffer == 0) {
            clearFramebuffer = GL30.glGenFramebuffers();
        }
        return clearFramebuffer;
    }

    private GlTextureView requireGlTexture(Object texture, String name) {
        if (texture instanceof GlTextureView glTexture) {
            return glTexture;
        }
        throw new IllegalStateException(name + " is not backed by OpenGL");
    }

    private void requireCompleteClearFramebuffer() {
        int status = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        if (status != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException(
                    "OpenGL depth clear framebuffer is incomplete: 0x" + Integer.toHexString(status)
            );
        }
    }

    private void draw(
            RenderTarget destination,
            ChunkSectionsToRender chunkSections,
            GpuBufferSlice projectionBuffer
    ) {
        RenderSystem.AutoStorageIndexBuffer sequential = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        GpuBuffer indexBuffer = chunkSections.maxIndicesRequired() == 0
                ? null
                : sequential.getBuffer(chunkSections.maxIndicesRequired());
        IndexType indexType = chunkSections.maxIndicesRequired() == 0 ? null : sequential.type();

        try (RenderPass commands = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "ShaderLink block depth prepass",
                Objects.requireNonNull(destination.getColorTextureView(), "depth prepass color target"),
                Optional.empty(),
                Objects.requireNonNull(destination.getDepthTextureView(), "depth prepass depth target"),
                OptionalDouble.empty()
        )) {
            RenderSystem.bindDefaultUniforms(commands);
            commands.setPipeline(PIPELINE);
            commands.setUniform("Projection", projectionBuffer);
            GpuSampler atlasSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST, true);
            commands.bindTexture("Sampler0", chunkSections.textureView(), atlasSampler);
            drawOpaque(commands, chunkSections, indexBuffer, indexType);
        }
    }

    private void drawOpaque(
            RenderPass commands,
            ChunkSectionsToRender chunkSections,
            @Nullable GpuBuffer indexBuffer,
            @Nullable IndexType indexType
    ) {
        for (ChunkSectionLayer layer : ChunkSectionLayerGroup.OPAQUE.layers()) {
            Int2ObjectOpenHashMap<List<RenderPass.Draw<GpuBufferSlice[]>>> groups =
                    chunkSections.drawGroupsPerLayer().get(layer);
            if (groups == null) {
                continue;
            }
            for (List<RenderPass.Draw<GpuBufferSlice[]>> draws : groups.values()) {
                if (!draws.isEmpty()) {
                    commands.drawMultipleIndexed(
                            draws,
                            indexBuffer,
                            indexType,
                            List.of("ChunkSection"),
                            chunkSections.chunkSectionInfos()
                    );
                }
            }
        }
    }

    private boolean hasOpaqueDraws(ChunkSectionsToRender chunkSections) {
        if (chunkSections.maxIndicesRequired() <= 0) {
            return false;
        }
        for (ChunkSectionLayer layer : ChunkSectionLayerGroup.OPAQUE.layers()) {
            Int2ObjectOpenHashMap<List<RenderPass.Draw<GpuBufferSlice[]>>> groups =
                    chunkSections.drawGroupsPerLayer().get(layer);
            if (groups == null) {
                continue;
            }
            for (List<RenderPass.Draw<GpuBufferSlice[]>> draws : groups.values()) {
                if (!draws.isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("block depth prepass is closed");
        }
    }

    @Override
    public void close() {
        if (!closed) {
            RenderSystem.assertOnRenderThread();
            closed = true;
            if (target != null) {
                target.destroyBuffers();
                target = null;
            }
            if (clearFramebuffer != 0) {
                GL30.glDeleteFramebuffers(clearFramebuffer);
                clearFramebuffer = 0;
            }
            sections = null;
            projection = null;
        }
    }
}
