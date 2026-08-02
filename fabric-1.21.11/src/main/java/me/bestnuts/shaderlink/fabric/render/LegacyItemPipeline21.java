package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.fabric.compat.ShaderPackState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class LegacyItemPipeline21 {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final LegacyRenderTypeFactory21 renderTypes = new LegacyRenderTypeFactory21("shaderlink_item_");
    private final LegacyRenderTypeFactory21 postCompositeRenderTypes = new LegacyRenderTypeFactory21("shaderlink_item_post_", true);
    private final PoseStack poseStack = new PoseStack();
    private final ShaderPackState shaderPackState;
    private final List<SubmitNodeStorage.ItemSubmit> capturedItems = new ArrayList<>();
    private volatile List<ScheduledRenderPass> passes = List.of();

    public LegacyItemPipeline21(CompiledPipelineRegistry pipelines, ShaderPackState shaderPackState) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
        this.shaderPackState = Objects.requireNonNull(shaderPackState, "shaderPackState");
    }

    public void refresh() {
        capturedItems.clear();
        renderTypes.clear();
        postCompositeRenderTypes.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.ITEM);
    }

    public void render(SubmitNodeCollection submits, MultiBufferSource.BufferSource buffers) {
        List<ScheduledRenderPass> current = passes;
        if (current.isEmpty()) return;
        if (shaderPackState.active()) {
            capturedItems.addAll(submits.getItemSubmits());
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
        try (ByteBufferBuilder storage = new ByteBufferBuilder(RenderType.BIG_BUFFER_SIZE)) {
            MultiBufferSource.BufferSource buffers = MultiBufferSource.immediate(storage);
            for (SubmitNodeStorage.ItemSubmit item : capturedItems) {
                for (ScheduledRenderPass scheduled : passes) render(item, scheduled, buffers, postCompositeRenderTypes);
            }
            buffers.endBatch();
        } finally {
            capturedItems.clear();
        }
    }

    public void reset() {
        passes = List.of();
        capturedItems.clear();
        renderTypes.clear();
        postCompositeRenderTypes.clear();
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
}
