package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.binding.MinecraftUniformBufferManager;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class PostCompositeGeometryRenderer implements AutoCloseable {

    private static final Logger LOGGER = LoggerFactory.getLogger(PostCompositeGeometryRenderer.class);

    private final GeometryReplayBindingFactory bindings;
    private final OpenGlGeometryReplayDevice device = new OpenGlGeometryReplayDevice();
    private final @Nullable BlockDepthPrepass blockDepthPrepass;
    private final GeometryDepthSource depthSource;
    private final List<GeometryReplayMesh> meshes = new ArrayList<>();
    private boolean failed;
    private boolean closed;

    public PostCompositeGeometryRenderer(MinecraftUniformBufferManager uniformBuffers) {
        this(uniformBuffers, null, GeometryDepthSource.unavailable());
    }

    public PostCompositeGeometryRenderer(
            MinecraftUniformBufferManager uniformBuffers,
            @Nullable BlockDepthPrepass blockDepthPrepass
    ) {
        this(uniformBuffers, blockDepthPrepass, GeometryDepthSource.unavailable());
    }

    public PostCompositeGeometryRenderer(
            MinecraftUniformBufferManager uniformBuffers,
            @Nullable BlockDepthPrepass blockDepthPrepass,
            GeometryDepthSource depthSource
    ) {
        this.bindings = new GeometryReplayBindingFactory(uniformBuffers);
        this.blockDepthPrepass = blockDepthPrepass;
        this.depthSource = Objects.requireNonNull(depthSource, "depthSource");
    }

    boolean available() {
        requireOpen();
        return !failed;
    }

    void add(@Nullable GeometryReplayMesh mesh) {
        requireOpen();
        if (mesh == null) {
            return;
        }
        if (failed) {
            mesh.close();
            return;
        }
        meshes.add(mesh);
    }

    public void beginFrame() {
        requireOpen();
        clearMeshes();
        bindings.beginFrame();
        depthSource.beginFrame();
    }

    public void captureDepth(RenderTarget target) {
        requireOpen();
        depthSource.capture(Objects.requireNonNull(target, "target"));
    }

    public void render(RenderTarget target) {
        requireOpen();
        if (failed) {
            clearMeshes();
            return;
        }
        try {
            GeometryDepthAttachment depth = resolveDepth(target);
            for (GeometryReplayMesh mesh : meshes) {
                for (CompiledRenderPass pass : mesh.passes()) {
                    device.draw(
                            pass,
                            mesh.mesh(),
                            target,
                            depth,
                            bindings.create(pass, mesh.state())
                    );
                }
            }
        } catch (RuntimeException exception) {
            disable("geometry", exception);
        } finally {
            clearMeshes();
        }
    }

    private GeometryDepthAttachment resolveDepth(RenderTarget target) {
        GeometryDepthAttachment resolved = depthSource.resolve(target);
        if (resolved != null) {
            return resolved;
        }
        if (blockDepthPrepass != null) {
            RenderTarget prepared = blockDepthPrepass.preparedTarget(target);
            if (prepared != null) {
                return GeometryDepthAttachment.from(prepared);
            }
        }
        return GeometryDepthAttachment.from(target);
    }

    void disable(String label, RuntimeException exception) {
        if (!failed) {
            failed = true;
            LOGGER.error(
                    "ShaderLink {} post-composite replay failed and was disabled until the next resource reload",
                    Objects.requireNonNull(label, "label"),
                    Objects.requireNonNull(exception, "exception")
            );
        }
    }

    public void reset() {
        requireOpen();
        clearMeshes();
        bindings.beginFrame();
        failed = false;
        if (blockDepthPrepass != null) {
            blockDepthPrepass.reset();
        }
        device.reset();
    }

    private void clearMeshes() {
        RuntimeException failure = null;
        for (GeometryReplayMesh mesh : meshes) {
            try {
                mesh.close();
            } catch (RuntimeException exception) {
                if (failure == null) {
                    failure = exception;
                } else {
                    failure.addSuppressed(exception);
                }
            }
        }
        meshes.clear();
        if (failure != null) {
            throw failure;
        }
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("post-composite geometry renderer is closed");
        }
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            RuntimeException failure = null;
            try {
                clearMeshes();
            } catch (RuntimeException exception) {
                failure = exception;
            }
            try {
                device.close();
            } catch (RuntimeException exception) {
                if (failure == null) {
                    failure = exception;
                } else {
                    failure.addSuppressed(exception);
                }
            }
            if (blockDepthPrepass != null) {
                try {
                    blockDepthPrepass.close();
                } catch (RuntimeException exception) {
                    if (failure == null) {
                        failure = exception;
                    } else {
                        failure.addSuppressed(exception);
                    }
                }
            }
            try {
                depthSource.close();
            } catch (RuntimeException exception) {
                if (failure == null) {
                    failure = exception;
                } else {
                    failure.addSuppressed(exception);
                }
            }
            if (failure != null) {
                throw failure;
            }
        }
    }
}
