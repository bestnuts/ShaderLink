package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

final class ParticleMeshCapture {

    private ParticleMeshCapture() {
    }

    static @Nullable GeometryReplayMesh capture(
            Consumer<VertexConsumer> particles,
            GeometryReplayState state,
            List<CompiledRenderPass> passes
    ) {
        ByteBufferBuilder storage = new ByteBufferBuilder(4096);
        MeshData mesh = null;
        try {
            BufferBuilder buffer = new BufferBuilder(storage, PrimitiveTopology.QUADS, DefaultVertexFormat.PARTICLE);
            particles.accept(buffer);
            mesh = buffer.build();
            if (mesh == null) {
                storage.close();
                return null;
            }
            return new GeometryReplayMesh(storage, mesh, state, passes);
        } catch (RuntimeException exception) {
            if (mesh != null) mesh.close();
            storage.close();
            throw exception;
        }
    }
}
