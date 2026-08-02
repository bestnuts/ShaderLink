package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.fabric.compat.ShaderPackState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class LegacyMapPipeline21 {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final LegacyRenderTypeFactory21 renderTypes = new LegacyRenderTypeFactory21("shaderlink_map_");
    private final LegacyRenderTypeFactory21 postCompositeRenderTypes = new LegacyRenderTypeFactory21("shaderlink_map_post_", true);
    private final ShaderPackState shaderPackState;
    private final List<CapturedMap> capturedMaps = new ArrayList<>();
    private volatile List<ScheduledRenderPass> passes = List.of();

    public LegacyMapPipeline21(CompiledPipelineRegistry pipelines, ShaderPackState shaderPackState) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
        this.shaderPackState = Objects.requireNonNull(shaderPackState, "shaderPackState");
    }

    public void refresh() {
        capturedMaps.clear();
        renderTypes.clear();
        postCompositeRenderTypes.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.MAP);
    }

    public void submit(
            SubmitNodeCollector collector,
            PoseStack poseStack,
            RenderType original,
            SubmitNodeCollector.CustomGeometryRenderer geometry
    ) {
        List<ScheduledRenderPass> current = passes;
        if (current.isEmpty()) {
            collector.submitCustomGeometry(poseStack, original, geometry);
            return;
        }
        if (shaderPackState.active() && RenderSystem.getProjectionType() == ProjectionType.PERSPECTIVE) {
            capturedMaps.add(new CapturedMap(
                    poseStack.last().copy(),
                    original,
                    geometry,
                    RenderSystem.getProjectionMatrixBuffer(),
                    RenderSystem.getProjectionType(),
                    new Matrix4f(RenderSystem.getModelViewMatrix())
            ));
            return;
        }
        submit(collector, poseStack, original, geometry, current, renderTypes);
    }

    public void beginFrame() {
        capturedMaps.clear();
    }

    public void renderAfterComposite() {
        if (capturedMaps.isEmpty()) return;
        GpuBufferSlice previousProjection = RenderSystem.getProjectionMatrixBuffer();
        ProjectionType previousProjectionType = RenderSystem.getProjectionType();
        Matrix4f previousModelView = new Matrix4f(RenderSystem.getModelViewMatrix());
        try (ByteBufferBuilder storage = new ByteBufferBuilder(RenderType.BIG_BUFFER_SIZE)) {
            MultiBufferSource.BufferSource buffers = MultiBufferSource.immediate(storage);
            for (CapturedMap capture : capturedMaps) {
                RenderSystem.setProjectionMatrix(capture.projection(), capture.projectionType());
                RenderSystem.getModelViewMatrix().set(capture.modelView());
                for (ScheduledRenderPass scheduled : passes) {
                    RenderType custom = postCompositeRenderTypes.resolve(scheduled.pass(), capture.renderType());
                    if (custom != null) capture.geometry().render(capture.pose(), buffers.getBuffer(custom));
                }
                buffers.endBatch();
            }
        } finally {
            RenderSystem.setProjectionMatrix(previousProjection, previousProjectionType);
            RenderSystem.getModelViewMatrix().set(previousModelView);
            capturedMaps.clear();
        }
    }

    public void reset() {
        passes = List.of();
        capturedMaps.clear();
        renderTypes.clear();
        postCompositeRenderTypes.clear();
    }

    private void submit(
            SubmitNodeCollector collector,
            PoseStack poseStack,
            RenderType original,
            SubmitNodeCollector.CustomGeometryRenderer geometry,
            List<ScheduledRenderPass> scheduledPasses,
            LegacyRenderTypeFactory21 renderTypeFactory
    ) {
        for (ScheduledRenderPass scheduled : scheduledPasses) {
            RenderType custom = renderTypeFactory.resolve(scheduled.pass(), original);
            if (custom != null) collector.submitCustomGeometry(poseStack, custom, geometry);
        }
    }

    private record CapturedMap(
            PoseStack.Pose pose,
            RenderType renderType,
            SubmitNodeCollector.CustomGeometryRenderer geometry,
            GpuBufferSlice projection,
            ProjectionType projectionType,
            Matrix4f modelView
    ) {

        private CapturedMap {
            Objects.requireNonNull(pose, "pose");
            Objects.requireNonNull(renderType, "renderType");
            Objects.requireNonNull(geometry, "geometry");
            Objects.requireNonNull(projection, "projection");
            Objects.requireNonNull(projectionType, "projectionType");
            modelView = new Matrix4f(Objects.requireNonNull(modelView, "modelView"));
        }
    }
}
