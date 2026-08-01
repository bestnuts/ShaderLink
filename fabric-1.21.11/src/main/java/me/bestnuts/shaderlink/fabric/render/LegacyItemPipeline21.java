package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.List;
import java.util.Objects;

public final class LegacyItemPipeline21 {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final LegacyRenderTypeFactory21 renderTypes = new LegacyRenderTypeFactory21("shaderlink_item_");
    private final PoseStack poseStack = new PoseStack();
    private volatile List<ScheduledRenderPass> passes = List.of();

    public LegacyItemPipeline21(CompiledPipelineRegistry pipelines) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
    }

    public void refresh() {
        renderTypes.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.ITEM);
    }

    public void render(SubmitNodeCollection submits, MultiBufferSource.BufferSource buffers) {
        List<ScheduledRenderPass> current = passes;
        if (current.isEmpty()) return;
        for (SubmitNodeStorage.ItemSubmit item : submits.getItemSubmits()) {
            for (ScheduledRenderPass scheduled : current) render(item, scheduled, buffers);
        }
    }

    public void reset() {
        passes = List.of();
        renderTypes.clear();
    }

    private void render(SubmitNodeStorage.ItemSubmit item, ScheduledRenderPass scheduled, MultiBufferSource.BufferSource buffers) {
        RenderType renderType = renderTypes.resolve(scheduled.pass(), item.renderType());
        if (renderType == null) return;
        poseStack.pushPose();
        poseStack.last().set(item.pose());
        ItemRenderer.renderItem(item.displayContext(), poseStack, buffers, item.lightCoords(), item.overlayCoords(), item.tintLayers(), item.quads(), renderType, ItemStackRenderState.FoilType.NONE);
        poseStack.popPose();
    }
}
