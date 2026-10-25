package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.api.pipeline.ItemRenderMode;
import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;
import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;

import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

final class ParticleShaderBindingPolicy {

    private static final Set<String> SAMPLERS = Set.of("Sampler0", "Sampler2");
    private static final Set<String> UNIFORM_BLOCKS = Set.of(
            "DynamicTransforms",
            "Projection",
            "Fog",
            "Globals",
            "Lighting"
    );
    private final Predicate<String> customUniformBlock;

    ParticleShaderBindingPolicy(Predicate<String> customUniformBlock) {
        this.customUniformBlock = Objects.requireNonNull(customUniformBlock, "customUniformBlock");
    }

    void validate(PreparedRenderPass pass) {
        validate(pass, Objects.requireNonNull(pass, "pass").program().bindings());
    }

    void validate(PreparedRenderPass pass, ShaderBindings bindings) {
        PreparedRenderPass renderPass = Objects.requireNonNull(pass, "pass");
        Objects.requireNonNull(bindings, "bindings");
        if (!renderPass.definition().itemSelectors().isEmpty()
                || renderPass.definition().itemRenderMode() != ItemRenderMode.OVERLAY) {
            throw new IllegalArgumentException("Particle selectors and mode require Minecraft 26.3 or later");
        }
        rejectUnsupported(
                "sampler",
                bindings.samplerNames(),
                SAMPLERS,
                name -> false
        );
        rejectUnsupported(
                "uniform block",
                bindings.uniformBlockNames(),
                UNIFORM_BLOCKS,
                customUniformBlock
        );
        if (!bindings.samplerNames().contains("Sampler0")) {
            throw new IllegalArgumentException("Particle pass requires Sampler0");
        }
    }

    private void rejectUnsupported(
            String kind,
            Iterable<String> names,
            Set<String> supported,
            Predicate<String> additionalSupport
    ) {
        for (String name : names) {
            if (!supported.contains(name) && !additionalSupport.test(name)) {
                throw new IllegalArgumentException("Unsupported particle " + kind + ": " + name);
            }
        }
    }
}
