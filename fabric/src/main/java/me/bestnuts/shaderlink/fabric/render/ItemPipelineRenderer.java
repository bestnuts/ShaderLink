package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public final class ItemPipelineRenderer {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final GeometryRenderTypeFactory renderTypes = new GeometryRenderTypeFactory("shaderlink_item_");
    private volatile List<ScheduledRenderPass> passes = List.of();

    public ItemPipelineRenderer(CompiledPipelineRegistry pipelines) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
    }

    public void refresh() {
        renderTypes.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.ITEM);
    }

    public void submit(
            RenderType originalType,
            PoseStack.Pose pose,
            BakedQuad quad,
            QuadInstance quadInstance,
            Function<RenderType, VertexConsumer> consumerFactory
    ) {
        for (ScheduledRenderPass scheduled : passes) {
            RenderType renderType = renderTypes.resolve(scheduled.pass(), originalType);
            if (renderType != null) {
                Objects.requireNonNull(consumerFactory.apply(renderType), "vertex consumer")
                        .putBakedQuad(
                                Objects.requireNonNull(pose, "pose"),
                                Objects.requireNonNull(quad, "quad"),
                                Objects.requireNonNull(quadInstance, "quadInstance")
                        );
            }
        }
    }

    public void reset() {
        passes = List.of();
        renderTypes.clear();
    }
}
