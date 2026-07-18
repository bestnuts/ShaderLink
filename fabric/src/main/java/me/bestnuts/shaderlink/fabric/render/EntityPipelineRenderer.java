package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import net.minecraft.client.renderer.SubmitNodeCollector;

import java.util.List;
import java.util.Objects;

public final class EntityPipelineRenderer {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final GeometryRenderTypeFactory renderTypes = new GeometryRenderTypeFactory("shaderlink_entity_");
    private volatile List<ScheduledRenderPass> passes = List.of();

    public EntityPipelineRenderer(CompiledPipelineRegistry pipelines) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
    }

    public void refresh() {
        renderTypes.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.ENTITY);
    }

    public SubmitNodeCollector intercept(SubmitNodeCollector collector) {
        SubmitNodeCollector delegate = Objects.requireNonNull(collector, "collector");
        List<ScheduledRenderPass> current = passes;
        if (current.isEmpty()) {
            return delegate;
        }
        return new EntitySubmitNodeCollector(delegate, current, renderTypes);
    }

    public void reset() {
        passes = List.of();
        renderTypes.clear();
    }
}
