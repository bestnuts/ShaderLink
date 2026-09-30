package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.List;
import java.util.Objects;

public final class MapPipelineRenderer {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final GeometryRenderTypeFactory renderTypes = new GeometryRenderTypeFactory("shaderlink_map_");
    private final RenderPassExecutionPolicy executionPolicy;
    private volatile List<ScheduledRenderPass> passes = List.of();

    public MapPipelineRenderer(CompiledPipelineRegistry pipelines, RenderPassExecutionPolicy executionPolicy) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
        this.executionPolicy = Objects.requireNonNull(executionPolicy, "executionPolicy");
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
        List<ScheduledRenderPass> current = passes;
        if (current.isEmpty()) {
            collector.submitCustomGeometry(poseStack, original, geometry);
            return;
        }
        if (!executionPolicy.allows(RenderPassType.MAP)) {
            RenderCompatibilityDiagnostics.instance().skipped(RenderPassType.MAP, RenderPassExecutionPolicy.ACTIVE_SHADER_PACK_REASON);
            collector.submitCustomGeometry(poseStack, original, geometry);
            return;
        }
        RenderCompatibilityDiagnostics.instance().executed(RenderPassType.MAP);
        for (ScheduledRenderPass scheduled : current) {
            RenderType custom = renderTypes.resolve(scheduled.pass(), original);
            if (custom != null) collector.submitCustomGeometry(poseStack, custom, geometry);
        }
    }

    public void reset() {
        passes = List.of();
        renderTypes.clear();
    }
}
