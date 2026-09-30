package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;

import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

final class MapShaderBindingPolicy {

    private static final Set<String> SAMPLERS = Set.of("Sampler0", "Sampler2");
    private static final Set<String> UNIFORM_BLOCKS = Set.of(
            "DynamicTransforms",
            "Projection",
            "Fog",
            "Globals"
    );
    private final Predicate<String> customUniformBlock;

    MapShaderBindingPolicy(Predicate<String> customUniformBlock) {
        this.customUniformBlock = Objects.requireNonNull(customUniformBlock, "customUniformBlock");
    }

    void validate(PreparedRenderPass pass) {
        PreparedRenderPass renderPass = Objects.requireNonNull(pass, "pass");
        for (String name : renderPass.program().bindings().samplerNames()) {
            if (!SAMPLERS.contains(name)) throw new IllegalArgumentException("Unsupported map sampler: " + name);
        }
        for (String name : renderPass.program().bindings().uniformBlockNames()) {
            if (!UNIFORM_BLOCKS.contains(name) && !customUniformBlock.test(name)) {
                throw new IllegalArgumentException("Unsupported map uniform block: " + name);
            }
        }
        if (!renderPass.program().bindings().samplerNames().contains("Sampler0")) {
            throw new IllegalArgumentException("Map pass requires Sampler0");
        }
    }
}
