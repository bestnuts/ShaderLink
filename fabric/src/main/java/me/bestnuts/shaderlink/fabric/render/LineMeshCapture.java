package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.List;

final class LineMeshCapture {

    private LineMeshCapture() {
    }

    static @Nullable GeometryReplayMesh capture(PoseStack.Pose pose, VoxelShape shape, RenderType type, int color, float width, List<CompiledRenderPass> passes) {
        GeometryReplayState state = GeometryReplayState.capture(type);
        ByteBufferBuilder storage = new ByteBufferBuilder(4096);
        MeshData mesh = null;
        try {
            BufferBuilder buffer = new BufferBuilder(storage, PrimitiveTopology.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
            Vector3f normal = new Vector3f();
            shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
                normal.set((float) (x2 - x1), (float) (y2 - y1), (float) (z2 - z1)).normalize();
                buffer.addVertex(pose, (float) x1, (float) y1, (float) z1).setColor(color).setNormal(pose, normal).setLineWidth(width);
                buffer.addVertex(pose, (float) x2, (float) y2, (float) z2).setColor(color).setNormal(pose, normal).setLineWidth(width);
            });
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
