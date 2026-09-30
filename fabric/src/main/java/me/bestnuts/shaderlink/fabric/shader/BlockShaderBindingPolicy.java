package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;

import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

final class BlockShaderBindingPolicy {

    private static final Set<String> SAMPLERS = Set.of("Sampler0", "Sampler2");
    private static final Set<String> UNIFORM_BLOCKS = Set.of(
            "ChunkSection",
            "TerrainUniform",
            "Projection",
            "Fog",
            "Globals",
            "Lighting"
    );
    private final Predicate<String> customUniformBlock;

    BlockShaderBindingPolicy() {
        this(name -> false);
    }

    BlockShaderBindingPolicy(Predicate<String> customUniformBlock) {
        this.customUniformBlock = Objects.requireNonNull(customUniformBlock, "customUniformBlock");
    }

    void validate(PreparedRenderPass pass) {
        PreparedRenderPass renderPass = Objects.requireNonNull(pass, "pass");
        rejectUnsupported(
                "sampler",
                renderPass.program().bindings().samplerNames(),
                SAMPLERS
        );
        rejectUnsupported(
                "uniform block",
                renderPass.program().bindings().uniformBlockNames(),
                UNIFORM_BLOCKS,
                customUniformBlock
        );
        if (!renderPass.program().bindings().samplerNames().contains("Sampler0")) {
            throw new IllegalArgumentException("Block pass requires Sampler0");
        }
        if (!renderPass.program().bindings().uniformBlockNames().contains("ChunkSection")) {
            throw new IllegalArgumentException("Block pass requires ChunkSection");
        }
    }

    private void rejectUnsupported(String kind, Iterable<String> names, Set<String> supported) {
        rejectUnsupported(kind, names, supported, name -> false);
    }

    private void rejectUnsupported(
            String kind,
            Iterable<String> names,
            Set<String> supported,
            Predicate<String> additionalSupport
    ) {
        for (String name : names) {
            if (!supported.contains(name) && !additionalSupport.test(name)) {
                throw new IllegalArgumentException("Unsupported block " + kind + ": " + name);
            }
        }
    }
}
