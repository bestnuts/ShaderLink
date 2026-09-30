package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

final class EntityModelMeshCapture {

    @Nullable <S> GeometryReplayMesh capture(
            Model<? super S> model,
            S state,
            PoseStack poseStack,
            RenderType renderType,
            int light,
            int overlay,
            int color,
            @Nullable UvMapping uvMapping,
            List<CompiledRenderPass> passes
    ) {
        Model<? super S> entityModel = Objects.requireNonNull(model, "model");
        PoseStack sourcePose = Objects.requireNonNull(poseStack, "poseStack");
        ByteBufferBuilder storage = new ByteBufferBuilder(4096);
        try {
            BufferBuilder buffer = new BufferBuilder(storage, PrimitiveTopology.QUADS, entityFormat());
            PoseStack replayPose = new PoseStack();
            replayPose.last().set(sourcePose.last());
            VertexConsumer consumer = uvMapping == null ? buffer : uvMapping.wrap(buffer);

            entityModel.setupAnim(state);
            entityModel.renderToBuffer(replayPose, consumer, light, overlay, color);
            MeshData mesh = buffer.build();
            if (mesh == null) {
                storage.close();
                return null;
            }
            return new GeometryReplayMesh(
                    storage,
                    mesh,
                    GeometryReplayState.capture(renderType),
                    passes
            );
        } catch (RuntimeException exception) {
            storage.close();
            throw exception;
        }
    }

    private com.mojang.renderpearl.api.vertex.VertexFormat entityFormat() {
        return com.mojang.blaze3d.vertex.DefaultVertexFormat.ENTITY;
    }
}
