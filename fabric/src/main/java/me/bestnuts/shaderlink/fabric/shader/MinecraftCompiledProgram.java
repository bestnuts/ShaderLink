package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import me.bestnuts.shaderlink.common.backend.CompiledProgram;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

public final class MinecraftCompiledProgram implements CompiledProgram {

    private final Map<MinecraftProgramVariant, PipelineVariant> variants;
    private final Runnable closeAction;
    private final AtomicBoolean closed = new AtomicBoolean();

    MinecraftCompiledProgram(
            Map<MinecraftProgramVariant, PipelineVariant> variants,
            Runnable closeAction
    ) {
        Map<MinecraftProgramVariant, PipelineVariant> programVariants = Map.copyOf(
                Objects.requireNonNull(variants, "variants")
        );
        if (programVariants.isEmpty()) {
            throw new IllegalArgumentException("At least one pipeline variant is required");
        }
        this.variants = programVariants;
        this.closeAction = Objects.requireNonNull(closeAction, "closeAction");
    }

    public RenderPipeline pipeline() {
        return pipeline(defaultVariant());
    }

    public RenderPipeline pipeline(MinecraftProgramVariant variant) {
        return variant(variant).pipeline();
    }

    public CompiledRenderPipeline compiledPipeline() {
        return variant(defaultVariant()).compiled();
    }

    private MinecraftProgramVariant defaultVariant() {
        return variants.containsKey(MinecraftProgramVariant.DEFAULT)
                ? MinecraftProgramVariant.DEFAULT
                : MinecraftProgramVariant.GUI_TEXT;
    }

    private PipelineVariant variant(MinecraftProgramVariant variant) {
        if (closed.get()) {
            throw new IllegalStateException("compiled program is closed");
        }
        PipelineVariant pipeline = variants.get(Objects.requireNonNull(variant, "variant"));
        if (pipeline == null) {
            throw new IllegalArgumentException("Pipeline variant is unavailable: " + variant);
        }
        return pipeline;
    }

    @Override
    public boolean isValid() {
        return !closed.get() && variants.values().stream().allMatch(variant -> !variant.compiled().isClosed());
    }

    @Override
    public void close() {
        if (closed.compareAndSet(false, true)) {
            closeAction.run();
        }
    }

    record PipelineVariant(RenderPipeline pipeline, CompiledRenderPipeline compiled) {

        PipelineVariant {
            Objects.requireNonNull(pipeline, "pipeline");
            Objects.requireNonNull(compiled, "compiled");
        }
    }
}
