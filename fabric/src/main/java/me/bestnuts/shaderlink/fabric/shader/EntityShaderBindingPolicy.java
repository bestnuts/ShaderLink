package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;
import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;

import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

final class EntityShaderBindingPolicy {

    private static final Set<String> SAMPLERS = Set.of("Sampler0", "Sampler1", "Sampler2");
    private static final Set<String> UNIFORM_BLOCKS = Set.of(
            "DynamicTransforms",
            "Projection",
            "Fog",
            "Globals",
            "Lighting"
    );
    private final Predicate<String> customUniformBlock;

    EntityShaderBindingPolicy() {
        this(name -> false);
    }

    EntityShaderBindingPolicy(Predicate<String> customUniformBlock) {
        this.customUniformBlock = Objects.requireNonNull(customUniformBlock, "customUniformBlock");
    }

    void validate(PreparedRenderPass pass) {
        validate(Objects.requireNonNull(pass, "pass").program().bindings());
    }

    void validate(ShaderBindings bindings) {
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
            throw new IllegalArgumentException("Entity pass requires Sampler0");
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
                throw new IllegalArgumentException("Unsupported entity " + kind + ": " + name);
            }
        }
    }
}
