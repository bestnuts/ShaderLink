package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.List;
import java.util.Objects;

public final class LegacyMapPipeline21 {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final LegacyRenderTypeFactory21 renderTypes = new LegacyRenderTypeFactory21("shaderlink_map_");
    private volatile List<ScheduledRenderPass> passes = List.of();

    public LegacyMapPipeline21(CompiledPipelineRegistry pipelines) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
    }

    public void refresh() {
        renderTypes.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.MAP);
    }

    public void submit(
            SubmitNodeCollector collector,
            PoseStack poseStack,
            RenderType original,
            SubmitNodeCollector.CustomGeometryRenderer geometry
    ) {
        collector.submitCustomGeometry(poseStack, original, geometry);
        for (ScheduledRenderPass scheduled : passes) {
            RenderType custom = renderTypes.resolve(scheduled.pass(), original);
            if (custom != null) collector.submitCustomGeometry(poseStack, custom, geometry);
        }
    }

    public void reset() {
        passes = List.of();
        renderTypes.clear();
    }
}
