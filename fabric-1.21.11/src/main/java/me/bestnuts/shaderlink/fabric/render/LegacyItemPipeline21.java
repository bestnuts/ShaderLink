package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.fabric.compat.ShaderPackState;
import me.bestnuts.shaderlink.fabric.shader.MinecraftProgramVariant;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class LegacyItemPipeline21 {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final LegacyRenderTypeFactory21 renderTypes = new LegacyRenderTypeFactory21("shaderlink_item_");
    private final LegacyRenderTypeFactory21 postCompositeRenderTypes = new LegacyRenderTypeFactory21("shaderlink_item_post_", true);
    private final LegacyRenderTypeFactory21 firstPersonRenderTypes = new LegacyRenderTypeFactory21("shaderlink_item_first_person_", true, MinecraftProgramVariant.ITEM_FIRST_PERSON);
    private final PoseStack poseStack = new PoseStack();
    private final ShaderPackState shaderPackState;
    private final List<CapturedItems> capturedItems = new ArrayList<>();
    private volatile List<ScheduledRenderPass> passes = List.of();

    public LegacyItemPipeline21(CompiledPipelineRegistry pipelines, ShaderPackState shaderPackState) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
        this.shaderPackState = Objects.requireNonNull(shaderPackState, "shaderPackState");
    }

    public void refresh() {
        capturedItems.clear();
        renderTypes.clear();
        postCompositeRenderTypes.clear();
        firstPersonRenderTypes.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.ITEM);
    }

    public void render(SubmitNodeCollection submits, MultiBufferSource.BufferSource buffers) {
        List<ScheduledRenderPass> current = passes;
        if (current.isEmpty()) return;
        if (shaderPackState.active()) {
            List<SubmitNodeStorage.ItemSubmit> items = List.copyOf(submits.getItemSubmits());
            if (!items.isEmpty()) {
                capturedItems.add(new CapturedItems(
                        items,
                        RenderSystem.getProjectionMatrixBuffer(),
                        RenderSystem.getProjectionType(),
                        new Matrix4f(RenderSystem.getModelViewMatrix())
                ));
            }
            return;
        }
        for (SubmitNodeStorage.ItemSubmit item : submits.getItemSubmits()) {
            for (ScheduledRenderPass scheduled : current) render(item, scheduled, buffers, renderTypes);
        }
    }

    public void beginFrame() {
        capturedItems.clear();
    }

    public void renderAfterComposite() {
        if (capturedItems.isEmpty()) return;
        GpuBufferSlice previousProjection = RenderSystem.getProjectionMatrixBuffer();
        ProjectionType previousProjectionType = RenderSystem.getProjectionType();
        Matrix4f previousModelView = new Matrix4f(RenderSystem.getModelViewMatrix());
        try (ByteBufferBuilder storage = new ByteBufferBuilder(RenderType.BIG_BUFFER_SIZE)) {
            MultiBufferSource.BufferSource buffers = MultiBufferSource.immediate(storage);
            for (CapturedItems capture : capturedItems) {
                RenderSystem.setProjectionMatrix(capture.projection(), capture.projectionType());
                RenderSystem.getModelViewMatrix().set(capture.modelView());
                for (SubmitNodeStorage.ItemSubmit item : capture.items()) {
                    LegacyRenderTypeFactory21 factory = item.displayContext().firstPerson() ? firstPersonRenderTypes : postCompositeRenderTypes;
                    for (ScheduledRenderPass scheduled : passes) render(item, scheduled, buffers, factory);
                }
                buffers.endBatch();
            }
        } finally {
            RenderSystem.setProjectionMatrix(previousProjection, previousProjectionType);
            RenderSystem.getModelViewMatrix().set(previousModelView);
            capturedItems.clear();
        }
    }

    public void reset() {
        passes = List.of();
        capturedItems.clear();
        renderTypes.clear();
        postCompositeRenderTypes.clear();
        firstPersonRenderTypes.clear();
    }

    private void render(
            SubmitNodeStorage.ItemSubmit item,
            ScheduledRenderPass scheduled,
            MultiBufferSource.BufferSource buffers,
            LegacyRenderTypeFactory21 renderTypeFactory
    ) {
        RenderType renderType = renderTypeFactory.resolve(scheduled.pass(), item.renderType());
        if (renderType == null) return;
        poseStack.pushPose();
        poseStack.last().set(item.pose());
        ItemRenderer.renderItem(item.displayContext(), poseStack, buffers, item.lightCoords(), item.overlayCoords(), item.tintLayers(), item.quads(), renderType, ItemStackRenderState.FoilType.NONE);
        poseStack.popPose();
    }

    private record CapturedItems(
            List<SubmitNodeStorage.ItemSubmit> items,
            GpuBufferSlice projection,
            ProjectionType projectionType,
            Matrix4f modelView
    ) {

        private CapturedItems {
            items = List.copyOf(Objects.requireNonNull(items, "items"));
            Objects.requireNonNull(projection, "projection");
            Objects.requireNonNull(projectionType, "projectionType");
            modelView = new Matrix4f(Objects.requireNonNull(modelView, "modelView"));
        }
    }
}
