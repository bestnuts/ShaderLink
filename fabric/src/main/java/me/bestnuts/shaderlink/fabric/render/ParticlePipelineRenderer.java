package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.QuadParticleFeatureRenderer;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ParticlePipelineRenderer {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final ParticleLayerFactory layers = new ParticleLayerFactory();
    private final RenderPassExecutionPolicy executionPolicy;
    private volatile List<ScheduledRenderPass> passes = List.of();

    public ParticlePipelineRenderer(CompiledPipelineRegistry pipelines) {
        this(pipelines, RenderPassExecutionPolicy.allowAll());
    }

    public ParticlePipelineRenderer(
            CompiledPipelineRegistry pipelines,
            RenderPassExecutionPolicy executionPolicy
    ) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
        this.executionPolicy = Objects.requireNonNull(executionPolicy, "executionPolicy");
    }

    public void refresh() {
        layers.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.PARTICLE);
    }

    public void submit(
            FeatureFrameContext context,
            List<QuadParticleFeatureRenderer.Submit> submits,
            Map<SingleQuadParticle.Layer, StagedVertexBuffer.Draw> draws
    ) {
        if (passes.isEmpty()) {
            return;
        }
        if (!executionPolicy.allows(RenderPassType.PARTICLE)) {
            RenderCompatibilityDiagnostics.instance().skipped(
                    RenderPassType.PARTICLE,
                    RenderPassExecutionPolicy.ACTIVE_SHADER_PACK_REASON
            );
            return;
        }

        FeatureFrameContext frameContext = Objects.requireNonNull(context, "context");
        Map<SingleQuadParticle.Layer, StagedVertexBuffer.Draw> preparedDraws =
                Objects.requireNonNull(draws, "draws");
        StagedVertexBuffer staged = frameContext.stagedVertexBuffer();

        for (QuadParticleFeatureRenderer.Submit submit : Objects.requireNonNull(submits, "submits")) {
            QuadParticleRenderState particles = submit.particles();
            if (particles.isEmpty()) {
                continue;
            }
            for (SingleQuadParticle.Layer original : List.copyOf(particles.layers())) {
                if (original.translucent() != submit.translucent()) {
                    continue;
                }
                for (ScheduledRenderPass scheduled : passes) {
                    SingleQuadParticle.Layer layer = layers.resolve(scheduled.pass(), original);
                    StagedVertexBuffer.Draw draw = preparedDraws.computeIfAbsent(
                            layer,
                            ignored -> staged.appendDraw(
                                    DefaultVertexFormat.PARTICLE,
                                    PrimitiveTopology.QUADS,
                                    null
                            )
                    );
                    particles.buildLayer(original, staged.getVertexBuilder(draw));
                    RenderCompatibilityDiagnostics.instance().executed(RenderPassType.PARTICLE);
                }
            }
        }
    }

    public void reset() {
        passes = List.of();
        layers.clear();
    }
}
