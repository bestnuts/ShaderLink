package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.RenderExecutionKind;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipeline;
import me.bestnuts.shaderlink.fabric.binding.MinecraftUniformBufferManager;
import me.bestnuts.shaderlink.fabric.binding.PassBindings;
import me.bestnuts.shaderlink.fabric.compat.ShaderPackState;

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

    public FullscreenPipelineExecutor(
            MinecraftUniformBufferManager uniformBuffers,
            ShaderPackState shaderPackState
    ) {
        this(
                new IntermediateRenderTargetPool(),
                new MinecraftPassBindingProvider(uniformBuffers),
                new AdaptiveFullscreenPassDevice(shaderPackState)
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
            RenderPassType type = scheduled.pass().prepared().definition().type();
            try {
                RenderTarget output = intermediates.output(index);
                if (requiresInputCopy(scheduled)) {
                    device.copy(input, output);
                }
                PassBindings bindings = bindingProvider.create(scheduled.pass(), input, destination);
                device.draw(scheduled.pass(), output, bindings);
                input = output;
                RenderCompatibilityDiagnostics.instance().executed(type);
            } catch (RuntimeException failure) {
                RenderCompatibilityDiagnostics.instance().failed(type, failure);
                throw failure;
            }
        }

        device.copy(input, destination);
    }

    private boolean requiresInputCopy(ScheduledRenderPass pass) {
        return pass.pass().prepared().definition().blendMode() != BlendMode.OPAQUE
                || pass.pass().prepared().definition().type().executionKind() == RenderExecutionKind.WORLD_STAGE;
    }

    public void reset() {
        device.reset();
    }

    @Override
    public void close() {
        RuntimeException failure = null;
        try {
            targetPool.close();
        } catch (RuntimeException exception) {
            failure = exception;
        }
        try {
            device.close();
        } catch (RuntimeException exception) {
            if (failure == null) {
                failure = exception;
            } else {
                failure.addSuppressed(exception);
            }
        }
        if (failure != null) {
            throw failure;
        }
    }
}
