package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

final class ItemGeometryBatch implements AutoCloseable {

    private final ByteBufferBuilder storage = new ByteBufferBuilder(4096);
    private final BufferBuilder buffer = new BufferBuilder(storage, PrimitiveTopology.QUADS, DefaultVertexFormat.ENTITY);
    private final GeometryReplayState state;
    private final List<CompiledRenderPass> passes;
    private boolean built;

    ItemGeometryBatch(RenderType sourceType, List<CompiledRenderPass> passes) {
        this.state = GeometryReplayState.capture(Objects.requireNonNull(sourceType, "sourceType"));
        this.passes = List.copyOf(Objects.requireNonNull(passes, "passes"));
    }

    void add(PoseStack.Pose pose, BakedQuad quad, QuadInstance quadInstance) {
        if (built) {
            throw new IllegalStateException("item geometry batch is already built");
        }
        buffer.putBakedQuad(
                Objects.requireNonNull(pose, "pose"),
                Objects.requireNonNull(quad, "quad"),
                Objects.requireNonNull(quadInstance, "quadInstance")
        );
    }

    @Nullable GeometryReplayMesh build() {
        if (built) {
            throw new IllegalStateException("item geometry batch is already built");
        }
        built = true;
        MeshData mesh = buffer.build();
        if (mesh == null) {
            storage.close();
            return null;
        }
        return new GeometryReplayMesh(storage, mesh, state, passes);
    }

    @Override
    public void close() {
        if (!built) {
            built = true;
            storage.close();
        }
    }
}
