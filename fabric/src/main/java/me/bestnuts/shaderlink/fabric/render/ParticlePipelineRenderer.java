package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.FilterMode;
import me.bestnuts.shaderlink.api.pipeline.ItemRenderMode;
import me.bestnuts.shaderlink.api.pipeline.ItemSelector;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.QuadParticleFeatureRenderer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntPredicate;
import org.jspecify.annotations.Nullable;

public final class ParticlePipelineRenderer {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final ParticleLayerFactory layers = new ParticleLayerFactory();
    private final RenderPassExecutionPolicy executionPolicy;
    private final @Nullable PostCompositeGeometryRenderer replay;
    private volatile List<ScheduledRenderPass> passes = List.of();

    public ParticlePipelineRenderer(CompiledPipelineRegistry pipelines) {
        this(pipelines, RenderPassExecutionPolicy.allowAll());
    }

    public ParticlePipelineRenderer(
            CompiledPipelineRegistry pipelines,
            RenderPassExecutionPolicy executionPolicy
    ) {
        this(pipelines, executionPolicy, null);
    }

    public ParticlePipelineRenderer(
            CompiledPipelineRegistry pipelines,
            RenderPassExecutionPolicy executionPolicy,
            @Nullable PostCompositeGeometryRenderer replay
    ) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
        this.executionPolicy = Objects.requireNonNull(executionPolicy, "executionPolicy");
        this.replay = replay;
    }

    public void refresh() {
        layers.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.PARTICLE);
    }

    /**
     * Which particles Minecraft should still draw itself, or {@code null} to draw all of them. A
     * replace pass takes the particles its selectors match away from Minecraft, so a shader pack
     * cannot draw them with its own particle program either.
     */
    public @Nullable IntPredicate vanillaFilter() {
        List<List<ItemSelector>> replaced = passes.stream()
                .map(scheduled -> scheduled.pass().prepared().definition())
                .filter(definition -> definition.itemRenderMode() == ItemRenderMode.REPLACE)
                .map(definition -> definition.itemSelectors())
                .toList();
        if (replaced.isEmpty()) {
            return null;
        }
        return color -> replaced.stream().noneMatch(selectors -> ParticleSelectorMatcher.matches(selectors, color));
    }

    public void submit(
            FeatureFrameContext context,
            List<QuadParticleFeatureRenderer.Submit> submits,
            Map<SingleQuadParticle.Layer, StagedVertexBuffer.Draw> draws,
            Map<SingleQuadParticle.Layer, AbstractTexture> textures
    ) {
        List<ScheduledRenderPass> current = passes;
        if (current.isEmpty()) {
            return;
        }
        if (executionPolicy.replaysAfterComposite(RenderPassType.PARTICLE) && replay != null) {
            if (replay.available()) {
                try {
                    capture(Objects.requireNonNull(context, "context"), submits, current);
                } catch (RuntimeException exception) {
                    replay.disable("particle", exception);
                }
            }
            return;
        }
        if (!executionPolicy.allows(RenderPassType.PARTICLE)) {
            RenderCompatibilityDiagnostics.instance().skipped(
                    RenderPassType.PARTICLE,
                    executionPolicy.skipReason()
            );
            return;
        }

        FeatureFrameContext frameContext = Objects.requireNonNull(context, "context");
        Map<SingleQuadParticle.Layer, StagedVertexBuffer.Draw> preparedDraws =
                Objects.requireNonNull(draws, "draws");
        Map<SingleQuadParticle.Layer, AbstractTexture> preparedTextures =
                Objects.requireNonNull(textures, "textures");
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
                for (ScheduledRenderPass scheduled : current) {
                    SingleQuadParticle.Layer layer = layers.resolve(scheduled.pass(), original);
                    StagedVertexBuffer.Draw draw = preparedDraws.computeIfAbsent(
                            layer,
                            ignored -> staged.appendDraw(
                                    DefaultVertexFormat.PARTICLE,
                                    PrimitiveTopology.QUADS,
                                    null
                            )
                    );
                    build(particles, original, scheduled.pass(), staged.getVertexBuilder(draw));
                    // Minecraft looks up each layer's texture and sizes the shared index buffer from
                    // what was requested while preparing, so both are filled like its own layers.
                    preparedTextures.computeIfAbsent(
                            layer,
                            ignored -> frameContext.textureManager().getTexture(original.textureAtlasLocation())
                    );
                    staged.requestIndexCount(draw);
                    RenderCompatibilityDiagnostics.instance().executed(RenderPassType.PARTICLE);
                }
            }
        }
    }

    /**
     * With a shader pack active the particles are captured as meshes and drawn after the pack has
     * composited, so their colors reach the main target unchanged. The transforms are written the same
     * way Minecraft writes them for its own particle groups.
     */
    private void capture(
            FeatureFrameContext context,
            List<QuadParticleFeatureRenderer.Submit> submits,
            List<ScheduledRenderPass> current
    ) {
        PostCompositeGeometryRenderer target = Objects.requireNonNull(replay, "replay");
        GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
                .writeTransform(RenderSystem.getModelViewMatrixCopy());
        GpuBufferSlice projection = RenderSystem.getProjectionMatrixBuffer();
        PreparedRenderType.Texture lightmap = new PreparedRenderType.Texture(
                "Sampler2",
                context.lightmap(),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)
        );
        for (QuadParticleFeatureRenderer.Submit submit : Objects.requireNonNull(submits, "submits")) {
            QuadParticleRenderState particles = submit.particles();
            if (particles.isEmpty()) {
                continue;
            }
            for (SingleQuadParticle.Layer original : List.copyOf(particles.layers())) {
                if (original.translucent() != submit.translucent()) {
                    continue;
                }
                AbstractTexture atlas = context.textureManager().getTexture(original.textureAtlasLocation());
                GeometryReplayState state = new GeometryReplayState(
                        transforms,
                        projection,
                        List.of(
                                new PreparedRenderType.Texture("Sampler0", atlas.getTextureView(), atlas.getSampler()),
                                lightmap
                        )
                );
                for (ScheduledRenderPass scheduled : current) {
                    target.add(ParticleMeshCapture.capture(
                            consumer -> build(particles, original, scheduled.pass(), consumer),
                            state,
                            List.of(scheduled.pass())
                    ));
                    RenderCompatibilityDiagnostics.instance().executed(RenderPassType.PARTICLE);
                }
            }
        }
    }

    private static void build(
            QuadParticleRenderState particles,
            SingleQuadParticle.Layer layer,
            CompiledRenderPass pass,
            VertexConsumer consumer
    ) {
        List<ItemSelector> selectors = pass.prepared().definition().itemSelectors();
        if (selectors.isEmpty()) {
            particles.buildLayer(layer, consumer);
            return;
        }
        ((ParticleColorFilteredBuilder) particles).shaderlink$buildLayer(
                layer,
                consumer,
                color -> ParticleSelectorMatcher.matches(selectors, color)
        );
    }

    public void reset() {
        passes = List.of();
        layers.clear();
    }
}
