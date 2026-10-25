package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;
import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;

import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

final class GuiTexturedShaderBindingPolicy {

    private static final Set<String> UNIFORM_BLOCKS = Set.of(
            "DynamicTransforms",
            "Projection",
            "Globals"
    );
    private final Predicate<String> customUniformBlock;

    GuiTexturedShaderBindingPolicy(Predicate<String> customUniformBlock) {
        this.customUniformBlock = Objects.requireNonNull(customUniformBlock, "customUniformBlock");
    }

    void validate(PreparedRenderPass pass) {
        validate(Objects.requireNonNull(pass, "pass").program().bindings());
    }

    void validate(ShaderBindings bindings) {
        Objects.requireNonNull(bindings, "bindings");
        if (!bindings.samplerNames().equals(java.util.List.of("Sampler0"))) {
            throw new IllegalArgumentException("GUI textured pass requires only Sampler0");
        }
        for (String name : bindings.uniformBlockNames()) {
            if (!UNIFORM_BLOCKS.contains(name) && !customUniformBlock.test(name)) {
                throw new IllegalArgumentException("Unsupported GUI textured uniform block: " + name);
            }
        }
    }
}
