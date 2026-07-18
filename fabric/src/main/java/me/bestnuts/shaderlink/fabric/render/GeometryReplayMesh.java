package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;

import java.util.List;
import java.util.Objects;

final class GeometryReplayMesh implements AutoCloseable {

    private final ByteBufferBuilder storage;
    private final MeshData mesh;
    private final GeometryReplayState state;
    private final List<CompiledRenderPass> passes;
    private boolean closed;

    GeometryReplayMesh(
            ByteBufferBuilder storage,
            MeshData mesh,
            GeometryReplayState state,
            List<CompiledRenderPass> passes
    ) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.mesh = Objects.requireNonNull(mesh, "mesh");
        this.state = Objects.requireNonNull(state, "state");
        this.passes = List.copyOf(Objects.requireNonNull(passes, "passes"));
    }

    MeshData mesh() {
        requireOpen();
        return mesh;
    }

    GeometryReplayState state() {
        requireOpen();
        return state;
    }

    List<CompiledRenderPass> passes() {
        requireOpen();
        return passes;
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("geometry replay mesh is closed");
        }
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            try {
                mesh.close();
            } finally {
                storage.close();
            }
        }
    }
}
