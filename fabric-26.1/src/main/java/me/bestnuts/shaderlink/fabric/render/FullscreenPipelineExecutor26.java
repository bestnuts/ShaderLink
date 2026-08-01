package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.RenderExecutionKind;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipeline;
import me.bestnuts.shaderlink.fabric.binding.MinecraftUniformBufferManager;
import me.bestnuts.shaderlink.fabric.binding.PassBindings;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

final class FullscreenPipelineExecutor26 implements AutoCloseable {

    private final IntermediateRenderTargetPool26 targets = new IntermediateRenderTargetPool26();
    private final PassBindingProvider bindings;
    private final FullscreenPassDevice device = new MinecraftFullscreenPassDevice26();

    FullscreenPipelineExecutor26(MinecraftUniformBufferManager uniformBuffers) {
        bindings = new MinecraftPassBindingProvider(Objects.requireNonNull(uniformBuffers, "uniformBuffers"));
    }

    void execute(Collection<? extends CompiledPipeline> pipelines, RenderPassType type, RenderTarget target) {
        execute(new RenderPassScheduler().schedule(pipelines, type), target);
    }

    void execute(Collection<? extends CompiledPipeline> pipelines, WorldRenderStage stage, RenderTarget target) {
        execute(new RenderPassScheduler().schedule(pipelines, stage), target);
    }

    private void execute(List<ScheduledRenderPass> passes, RenderTarget target) {
        if (passes.isEmpty()) return;
        RenderTarget input = Objects.requireNonNull(target, "target");
        for (int index = 0; index < passes.size(); index++) {
            ScheduledRenderPass scheduled = passes.get(index);
            RenderTarget output = targets.output(target, index);
            if (requiresInputCopy(scheduled)) device.copy(input, output);
            PassBindings passBindings = bindings.create(scheduled.pass(), input, target);
            device.draw(scheduled.pass(), output, passBindings);
            input = output;
        }
        device.copy(input, target);
    }

    private boolean requiresInputCopy(ScheduledRenderPass pass) {
        return pass.pass().prepared().definition().blendMode() != BlendMode.OPAQUE
                || pass.pass().prepared().definition().type().executionKind() == RenderExecutionKind.WORLD_STAGE;
    }

    @Override
    public void close() {
        targets.close();
        device.close();
    }
}
