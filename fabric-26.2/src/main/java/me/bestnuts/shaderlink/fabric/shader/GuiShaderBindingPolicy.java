package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;
import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;

import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

final class GuiShaderBindingPolicy {

    private static final Set<String> UNIFORM_BLOCKS = Set.of(
            "DynamicTransforms",
            "Projection",
            "Globals"
    );
    private final Predicate<String> customUniformBlock;

    GuiShaderBindingPolicy(Predicate<String> customUniformBlock) {
        this.customUniformBlock = Objects.requireNonNull(customUniformBlock, "customUniformBlock");
    }

    void validate(PreparedRenderPass pass) {
        validate(Objects.requireNonNull(pass, "pass").program().bindings());
    }

    void validate(ShaderBindings bindings) {
        Objects.requireNonNull(bindings, "bindings");
        if (!bindings.samplerNames().isEmpty()) {
            throw new IllegalArgumentException("GUI pass does not support samplers");
        }
        for (String name : bindings.uniformBlockNames()) {
            if (!UNIFORM_BLOCKS.contains(name) && !customUniformBlock.test(name)) {
                throw new IllegalArgumentException("Unsupported GUI uniform block: " + name);
            }
        }
    }
}
