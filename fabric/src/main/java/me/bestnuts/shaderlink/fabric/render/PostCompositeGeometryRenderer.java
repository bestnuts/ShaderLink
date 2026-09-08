package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.binding.MinecraftUniformBufferManager;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.world.item.ItemDisplayContext;

public final class PostCompositeGeometryRenderer implements AutoCloseable {

    private static final Logger LOGGER = LoggerFactory.getLogger(PostCompositeGeometryRenderer.class);

    private final GeometryReplayBindingFactory bindings;
    private final OpenGlGeometryReplayDevice device = new OpenGlGeometryReplayDevice();
    private final @Nullable BlockDepthPrepass blockDepthPrepass;
    private final GeometryDepthSource depthSource;
    private final List<GeometryReplayMesh> meshes = new ArrayList<>();
    private final List<GeometryReplayMesh> avatarDepthMeshes = new ArrayList<>();
    private final Map<ItemBatchKey, ItemGeometryBatch> itemBatches = new LinkedHashMap<>();
    private @Nullable String lastDepthSignature;
    private int avatarDepthAttempts;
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

    void addAvatarDepth(@Nullable GeometryReplayMesh mesh) {
        requireOpen();
        avatarDepthAttempts++;
        if (mesh == null) return;
        if (failed) {
            mesh.close();
            return;
        }
        avatarDepthMeshes.add(mesh);
    }

    void addItemQuad(
            ItemDisplayContext displayContext,
            RenderType sourceType,
            PoseStack.Pose pose,
            BakedQuad quad,
            QuadInstance quadInstance,
            List<CompiledRenderPass> passes
    ) {
        requireOpen();
        if (failed) {
            return;
        }
        ItemBatchKey key = new ItemBatchKey(
                displayContext,
                IdentityReference.of(sourceType),
                IdentityReference.of(pose)
        );
        itemBatches.computeIfAbsent(key, ignored -> new ItemGeometryBatch(sourceType, passes))
                .add(pose, quad, quadInstance);
    }

    public void beginFrame() {
        requireOpen();
        clearMeshes();
        clearAvatarDepthMeshes();
        clearItemBatches();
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
            clearAvatarDepthMeshes();
            clearItemBatches();
            return;
        }
        try {
            boolean hasItems = !itemBatches.isEmpty();
            flushItemBatches();
            GeometryDepthChoice depth = resolveDepth(target);
            logDepthSelection(depth, hasItems);
            if (hasItems) {
                for (GeometryReplayMesh mesh : avatarDepthMeshes) {
                    device.drawDepth(mesh.mesh(), depth.attachment(), mesh.state());
                }
            }
            for (GeometryReplayMesh mesh : meshes) {
                for (CompiledRenderPass pass : mesh.passes()) {
                    device.draw(
                            pass,
                            mesh.mesh(),
                            target,
                            depth.attachment(),
                            bindings.create(pass, mesh.state())
                    );
                }
            }
        } catch (RuntimeException exception) {
            disable("geometry", exception);
        } finally {
            clearMeshes();
            clearAvatarDepthMeshes();
            clearItemBatches();
        }
    }

    private void logDepthSelection(GeometryDepthChoice depth, boolean hasItems) {
        String signature = depth.kind() + "/" + depth.attachment().convention()
                + "/avatarDepth=" + avatarDepthMeshes.size()
                + "/attempts=" + avatarDepthAttempts
                + "/items=" + hasItems;
        if (signature.equals(lastDepthSignature)) {
            return;
        }
        lastDepthSignature = signature;
        LOGGER.info(
                "ShaderLink post-composite replay depth source={} convention={} avatarDepthMeshes={}"
                        + " avatarSubmissions={} items={}",
                depth.kind(),
                depth.attachment().convention(),
                avatarDepthMeshes.size(),
                avatarDepthAttempts,
                hasItems
        );
    }

    private GeometryDepthChoice resolveDepth(RenderTarget target) {
        GeometryDepthAttachment captured = depthSource.resolve(target);
        GeometryDepthAttachment output = GeometryDepthAttachment.from(target);
        GeometryDepthAttachment prepass = null;
        if (blockDepthPrepass != null) {
            RenderTarget prepared = blockDepthPrepass.preparedTarget(target);
            if (prepared != null) {
                prepass = GeometryDepthAttachment.from(prepared);
            }
        }
        return GeometryDepthSelection.resolve(
                captured,
                output,
                prepass,
                depthSource.fallback()
        );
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
        clearAvatarDepthMeshes();
        clearItemBatches();
        bindings.beginFrame();
        lastDepthSignature = null;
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

    private void clearAvatarDepthMeshes() {
        RuntimeException failure = null;
        for (GeometryReplayMesh mesh : avatarDepthMeshes) {
            try {
                mesh.close();
            } catch (RuntimeException exception) {
                if (failure == null) failure = exception;
                else failure.addSuppressed(exception);
            }
        }
        avatarDepthMeshes.clear();
        avatarDepthAttempts = 0;
        if (failure != null) throw failure;
    }

    private void flushItemBatches() {
        List<ItemGeometryBatch> batches = List.copyOf(itemBatches.values());
        itemBatches.clear();
        for (ItemGeometryBatch batch : batches) {
            try {
                add(batch.build());
            } catch (RuntimeException exception) {
                batch.close();
                throw exception;
            }
        }
    }

    private void clearItemBatches() {
        RuntimeException failure = null;
        for (ItemGeometryBatch batch : itemBatches.values()) {
            try {
                batch.close();
            } catch (RuntimeException exception) {
                if (failure == null) {
                    failure = exception;
                } else {
                    failure.addSuppressed(exception);
                }
            }
        }
        itemBatches.clear();
        if (failure != null) {
            throw failure;
        }
    }

    private record ItemBatchKey(
            ItemDisplayContext displayContext,
            IdentityReference<RenderType> renderType,
            IdentityReference<PoseStack.Pose> pose
    ) {

        private ItemBatchKey {
            Objects.requireNonNull(displayContext, "displayContext");
            Objects.requireNonNull(renderType, "renderType");
            Objects.requireNonNull(pose, "pose");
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
                clearAvatarDepthMeshes();
            } catch (RuntimeException exception) {
                if (failure == null) failure = exception;
                else failure.addSuppressed(exception);
            }
            try {
                clearItemBatches();
            } catch (RuntimeException exception) {
                if (failure == null) {
                    failure = exception;
                } else {
                    failure.addSuppressed(exception);
                }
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
