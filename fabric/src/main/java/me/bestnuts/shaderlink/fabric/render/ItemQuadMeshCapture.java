package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.PrimitiveTopology;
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

final class ItemQuadMeshCapture {

    @Nullable GeometryReplayMesh capture(
            PoseStack.Pose pose,
            BakedQuad quad,
            QuadInstance quadInstance,
            RenderType sourceType,
            List<CompiledRenderPass> passes
    ) {
        List<CompiledRenderPass> renderPasses = List.copyOf(Objects.requireNonNull(passes, "passes"));
        if (renderPasses.isEmpty()) {
            throw new IllegalArgumentException("item replay requires at least one pass");
        }
        ByteBufferBuilder storage = new ByteBufferBuilder(256);
        try {
            BufferBuilder buffer = new BufferBuilder(storage, PrimitiveTopology.QUADS, DefaultVertexFormat.ENTITY);
            buffer.putBakedQuad(
                    Objects.requireNonNull(pose, "pose"),
                    Objects.requireNonNull(quad, "quad"),
                    Objects.requireNonNull(quadInstance, "quadInstance")
            );
            MeshData mesh = buffer.build();
            if (mesh == null) {
                storage.close();
                return null;
            }
            return new GeometryReplayMesh(
                    storage,
                    mesh,
                    GeometryReplayState.capture(sourceType),
                    renderPasses
            );
        } catch (RuntimeException exception) {
            storage.close();
            throw exception;
        }
    }
}
