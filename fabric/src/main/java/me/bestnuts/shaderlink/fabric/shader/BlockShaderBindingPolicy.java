package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;
import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;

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
        validate(Objects.requireNonNull(pass, "pass").program().bindings(), true);
    }

    /**
     * @param requireChunkSection whether the variant reads chunk data from {@code ChunkSection}; the
     *        multi-draw variant reads it from instanced vertex attributes instead
     */
    void validate(ShaderBindings bindings, boolean requireChunkSection) {
        Objects.requireNonNull(bindings, "bindings");
        rejectUnsupported(
                "sampler",
                bindings.samplerNames(),
                SAMPLERS
        );
        rejectUnsupported(
                "uniform block",
                bindings.uniformBlockNames(),
                UNIFORM_BLOCKS,
                customUniformBlock
        );
        if (!bindings.samplerNames().contains("Sampler0")) {
            throw new IllegalArgumentException("Block pass requires Sampler0");
        }
        if (requireChunkSection && !bindings.uniformBlockNames().contains("ChunkSection")) {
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
