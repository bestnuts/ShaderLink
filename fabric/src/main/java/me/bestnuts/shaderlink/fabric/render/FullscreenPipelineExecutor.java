package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.RenderExecutionKind;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipeline;
import me.bestnuts.shaderlink.fabric.binding.MinecraftUniformBufferManager;
import me.bestnuts.shaderlink.fabric.binding.PassBindings;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

public final class FullscreenPipelineExecutor implements AutoCloseable {

    private final IntermediateRenderTargetPool targetPool;
    private final PassBindingProvider bindingProvider;
    private final FullscreenPassDevice device;

    public FullscreenPipelineExecutor(MinecraftUniformBufferManager uniformBuffers) {
        this(
                new IntermediateRenderTargetPool(),
                new MinecraftPassBindingProvider(uniformBuffers),
                new MinecraftFullscreenPassDevice()
        );
    }

    FullscreenPipelineExecutor(
            IntermediateRenderTargetPool targetPool,
            PassBindingProvider bindingProvider,
            FullscreenPassDevice device
    ) {
        this.targetPool = Objects.requireNonNull(targetPool, "targetPool");
        this.bindingProvider = Objects.requireNonNull(bindingProvider, "bindingProvider");
        this.device = Objects.requireNonNull(device, "device");
    }

    public void execute(Collection<? extends CompiledPipeline> pipelines, RenderTarget target) {
        executeScheduled(new RenderPassScheduler().schedule(pipelines, RenderPassType.FULLSCREEN), target);
    }

    void executeScheduled(List<ScheduledRenderPass> passes, RenderTarget target) {
        if (passes.isEmpty()) {
            return;
        }

        RenderTarget destination = Objects.requireNonNull(target, "target");
        IntermediateTargets intermediates = targetPool.acquire(destination);
        RenderTarget input = destination;

        for (int index = 0; index < passes.size(); index++) {
            ScheduledRenderPass scheduled = passes.get(index);
            RenderTarget output = intermediates.output(index);
            if (requiresInputCopy(scheduled)) {
                device.copy(input, output);
            }
            PassBindings bindings = bindingProvider.create(scheduled.pass(), input, destination);
            device.draw(scheduled.pass(), output, bindings);
            input = output;
        }

        device.copy(input, destination);
    }

    private boolean requiresInputCopy(ScheduledRenderPass pass) {
        return pass.pass().prepared().definition().blendMode() != BlendMode.OPAQUE
                || pass.pass().prepared().definition().type().executionKind() == RenderExecutionKind.WORLD_STAGE;
    }

    @Override
    public void close() {
        targetPool.close();
    }
}
