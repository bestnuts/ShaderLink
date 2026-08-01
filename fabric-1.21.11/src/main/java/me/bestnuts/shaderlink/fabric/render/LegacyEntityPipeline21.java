package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import net.minecraft.client.renderer.SubmitNodeCollector;

import java.util.List;
import java.util.Objects;

public final class LegacyEntityPipeline21 {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final LegacyRenderTypeFactory21 renderTypes = new LegacyRenderTypeFactory21("shaderlink_entity_");
    private volatile List<ScheduledRenderPass> passes = List.of();

    public LegacyEntityPipeline21(CompiledPipelineRegistry pipelines) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
    }

    public void refresh() {
        renderTypes.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.ENTITY);
    }

    public SubmitNodeCollector intercept(SubmitNodeCollector collector) {
        return passes.isEmpty() ? collector : new LegacySubmitCollector21(collector, passes, renderTypes);
    }

    public void reset() {
        passes = List.of();
        renderTypes.clear();
    }
}
