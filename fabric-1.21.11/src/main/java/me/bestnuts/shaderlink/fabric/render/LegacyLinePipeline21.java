package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public final class LegacyLinePipeline21 {

    private final CompiledPipelineRegistry pipelines;
    private final RenderPassScheduler scheduler = new RenderPassScheduler();
    private final LegacyRenderTypeFactory21 renderTypes = new LegacyRenderTypeFactory21("shaderlink_line_");
    private volatile List<ScheduledRenderPass> passes = List.of();

    public LegacyLinePipeline21(CompiledPipelineRegistry pipelines) {
        this.pipelines = Objects.requireNonNull(pipelines, "pipelines");
    }

    public void refresh() {
        renderTypes.clear();
        passes = scheduler.schedule(pipelines.pipelines(), RenderPassType.LINE);
    }

    public void render(
            MultiBufferSource.BufferSource buffers,
            RenderType original,
            Consumer<VertexConsumer> draw
    ) {
        List<ScheduledRenderPass> current = passes;
        if (current.isEmpty()) {
            draw.accept(buffers.getBuffer(original));
            return;
        }
        for (ScheduledRenderPass scheduled : current) {
            RenderType custom = renderTypes.resolve(scheduled.pass(), original);
            if (custom != null) draw.accept(buffers.getBuffer(custom));
        }
    }

    public void reset() {
        passes = List.of();
        renderTypes.clear();
    }
}
