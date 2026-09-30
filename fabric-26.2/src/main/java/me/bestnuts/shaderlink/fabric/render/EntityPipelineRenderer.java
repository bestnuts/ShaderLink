package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public final class EntityPipelineRenderer {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final GeometryRenderTypeFactory renderTypes = new GeometryRenderTypeFactory("shaderlink_entity_");
    private final RenderPassExecutionPolicy executionPolicy;
    private final @Nullable EntityPostCompositeReplay postCompositeReplay;
    private volatile List<ScheduledRenderPass> passes = List.of();

    public EntityPipelineRenderer(CompiledPipelineRegistry pipelines) {
        this(pipelines, RenderPassExecutionPolicy.allowAll(), (EntityPostCompositeReplay) null);
    }

    public EntityPipelineRenderer(
            CompiledPipelineRegistry pipelines,
            RenderPassExecutionPolicy executionPolicy
    ) {
        this(pipelines, executionPolicy, (EntityPostCompositeReplay) null);
    }

    public EntityPipelineRenderer(
            CompiledPipelineRegistry pipelines,
            RenderPassExecutionPolicy executionPolicy,
            PostCompositeGeometryRenderer geometryRenderer
    ) {
        this(pipelines, executionPolicy, new EntityPostCompositeReplay(geometryRenderer));
    }

    private EntityPipelineRenderer(
            CompiledPipelineRegistry pipelines,
            RenderPassExecutionPolicy executionPolicy,
            @Nullable EntityPostCompositeReplay postCompositeReplay
    ) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
        this.executionPolicy = Objects.requireNonNull(executionPolicy, "executionPolicy");
        this.postCompositeReplay = postCompositeReplay;
    }

    public void refresh() {
        renderTypes.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.ENTITY);
    }

    public SubmitNodeCollector intercept(SubmitNodeCollector collector) {
        return intercept(collector, false);
    }

    public SubmitNodeCollector intercept(SubmitNodeCollector collector, boolean captureAvatarDepth) {
        SubmitNodeCollector delegate = Objects.requireNonNull(collector, "collector");
        List<ScheduledRenderPass> current = passes;
        boolean captureDepth = captureAvatarDepth
                && postCompositeReplay != null
                && executionPolicy.capturesAvatarDepth()
                && postCompositeReplay.needsAvatarDepth();
        if (executionPolicy.replaysAfterComposite(RenderPassType.ENTITY)) {
            EntityPostCompositeReplay replay = requirePostCompositeReplay();
            if (!current.isEmpty()) RenderCompatibilityDiagnostics.instance().executed(RenderPassType.ENTITY);
            return new EntitySubmitNodeCollector(
                    delegate,
                    new PostCompositeEntityModelSubmission(replay, current, captureDepth)
            );
        }
        if (captureDepth) {
            return new EntitySubmitNodeCollector(
                    delegate,
                    new PostCompositeEntityModelSubmission(requirePostCompositeReplay(), List.of(), true)
            );
        }
        if (current.isEmpty()) return delegate;
        if (!executionPolicy.allows(RenderPassType.ENTITY)) {
            RenderCompatibilityDiagnostics.instance().skipped(
                    RenderPassType.ENTITY,
                    RenderPassExecutionPolicy.ACTIVE_SHADER_PACK_REASON
            );
            return delegate;
        }
        RenderCompatibilityDiagnostics.instance().executed(RenderPassType.ENTITY);
        return new EntitySubmitNodeCollector(
                delegate,
                new ImmediateEntityModelSubmission(current, renderTypes)
        );
    }

    public void reset() {
        passes = List.of();
        renderTypes.clear();
    }

    private EntityPostCompositeReplay requirePostCompositeReplay() {
        if (postCompositeReplay == null) {
            throw new IllegalStateException("entity post-composite replay is not configured");
        }
        return postCompositeReplay;
    }
}
