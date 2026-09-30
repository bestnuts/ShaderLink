package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

public final class LinePipelineRenderer {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final GeometryRenderTypeFactory renderTypes = new GeometryRenderTypeFactory("shaderlink_line_");
    private final RenderPassExecutionPolicy executionPolicy;
    private final @Nullable PostCompositeGeometryRenderer replay;
    private volatile List<ScheduledRenderPass> passes = List.of();

    public LinePipelineRenderer(CompiledPipelineRegistry pipelines, RenderPassExecutionPolicy executionPolicy) {
        this(pipelines, executionPolicy, null);
    }

    public LinePipelineRenderer(CompiledPipelineRegistry pipelines, RenderPassExecutionPolicy executionPolicy, @Nullable PostCompositeGeometryRenderer replay) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
        this.executionPolicy = Objects.requireNonNull(executionPolicy, "executionPolicy");
        this.replay = replay;
    }

    public void refresh() {
        renderTypes.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.LINE);
    }

    public void submit(
            SubmitNodeCollector collector,
            PoseStack poseStack,
            VoxelShape shape,
            RenderType original,
            int color,
            float lineWidth,
            boolean highPriority
    ) {
        List<ScheduledRenderPass> current = passes;
        if (current.isEmpty()) {
            collector.submitShapeOutline(poseStack, shape, original, color, lineWidth, highPriority);
            return;
        }
        if (executionPolicy.replaysAfterComposite(RenderPassType.LINE) && replay != null) {
            if (replay.available()) {
                try {
                    replay.add(LineMeshCapture.capture(poseStack.last(), shape, original, color, lineWidth, current.stream().map(ScheduledRenderPass::pass).toList()));
                    RenderCompatibilityDiagnostics.instance().executed(RenderPassType.LINE);
                    return;
                } catch (RuntimeException exception) {
                    replay.disable("line", exception);
                }
            }
            collector.submitShapeOutline(poseStack, shape, original, color, lineWidth, highPriority);
            return;
        }
        if (!executionPolicy.allows(RenderPassType.LINE)) {
            RenderCompatibilityDiagnostics.instance().skipped(RenderPassType.LINE, RenderPassExecutionPolicy.ACTIVE_SHADER_PACK_REASON);
            collector.submitShapeOutline(poseStack, shape, original, color, lineWidth, highPriority);
            return;
        }
        RenderCompatibilityDiagnostics.instance().executed(RenderPassType.LINE);
        for (ScheduledRenderPass scheduled : current) {
            RenderType custom = renderTypes.resolve(scheduled.pass(), original);
            if (custom != null) collector.submitShapeOutline(poseStack, shape, custom, color, lineWidth, highPriority);
        }
    }

    public void reset() {
        passes = List.of();
        renderTypes.clear();
    }
}
