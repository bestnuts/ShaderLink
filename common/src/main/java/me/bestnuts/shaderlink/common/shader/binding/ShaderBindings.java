package me.bestnuts.shaderlink.common.shader.binding;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record ShaderBindings(
        List<ShaderSamplerBinding> samplers,
        List<ShaderUniformBlockBinding> uniformBlocks
) {

    public static final ShaderBindings EMPTY = new ShaderBindings(List.of(), List.of());

    public ShaderBindings {
        samplers = List.copyOf(Objects.requireNonNull(samplers, "samplers"));
        uniformBlocks = List.copyOf(Objects.requireNonNull(uniformBlocks, "uniformBlocks"));
        validate(samplers, uniformBlocks);
    }

    public ShaderBindings merge(ShaderBindings other) {
        ShaderBindings bindings = Objects.requireNonNull(other, "other");
        Map<String, ShaderSamplerBinding> mergedSamplers = indexedSamplers(samplers);
        Map<String, ShaderUniformBlockBinding> mergedBlocks = indexedBlocks(uniformBlocks);

        for (ShaderSamplerBinding sampler : bindings.samplers()) {
            ShaderSamplerBinding current = mergedSamplers.putIfAbsent(sampler.name(), sampler);
            if (current != null && !current.type().equals(sampler.type())) {
                throw new ShaderBindingException(
                        "Sampler " + sampler.name() + " has conflicting types: "
                                + current.type() + " and " + sampler.type()
                );
            }
        }
        for (ShaderUniformBlockBinding block : bindings.uniformBlocks()) {
            ShaderUniformBlockBinding current = mergedBlocks.putIfAbsent(block.name(), block);
            if (current != null && !current.signature().equals(block.signature())) {
                throw new ShaderBindingException("Uniform block " + block.name() + " has conflicting declarations");
            }
        }

        rejectCrossKindNames(mergedSamplers, mergedBlocks);
        return new ShaderBindings(List.copyOf(mergedSamplers.values()), List.copyOf(mergedBlocks.values()));
    }

    public List<String> samplerNames() {
        return samplers.stream().map(ShaderSamplerBinding::name).toList();
    }

    public List<String> uniformBlockNames() {
        return uniformBlocks.stream().map(ShaderUniformBlockBinding::name).toList();
    }

    private static void validate(
            List<ShaderSamplerBinding> samplers,
            List<ShaderUniformBlockBinding> uniformBlocks
    ) {
        Map<String, ShaderSamplerBinding> indexedSamplers = uniqueSamplers(samplers);
        Map<String, ShaderUniformBlockBinding> indexedBlocks = uniqueBlocks(uniformBlocks);
        rejectCrossKindNames(indexedSamplers, indexedBlocks);
    }

    private static Map<String, ShaderSamplerBinding> uniqueSamplers(List<ShaderSamplerBinding> samplers) {
        Map<String, ShaderSamplerBinding> indexed = new LinkedHashMap<>();
        for (ShaderSamplerBinding sampler : samplers) {
            ShaderSamplerBinding current = indexed.putIfAbsent(sampler.name(), sampler);
            if (current != null) {
                throw new ShaderBindingException("Duplicate sampler binding: " + sampler.name());
            }
        }
        return indexed;
    }

    private static Map<String, ShaderUniformBlockBinding> uniqueBlocks(
            List<ShaderUniformBlockBinding> uniformBlocks
    ) {
        Map<String, ShaderUniformBlockBinding> indexed = new LinkedHashMap<>();
        for (ShaderUniformBlockBinding block : uniformBlocks) {
            ShaderUniformBlockBinding current = indexed.putIfAbsent(block.name(), block);
            if (current != null) {
                throw new ShaderBindingException("Duplicate uniform block binding: " + block.name());
            }
        }
        return indexed;
    }

    private static Map<String, ShaderSamplerBinding> indexedSamplers(List<ShaderSamplerBinding> samplers) {
        Map<String, ShaderSamplerBinding> indexed = new LinkedHashMap<>();
        samplers.forEach(sampler -> indexed.putIfAbsent(sampler.name(), sampler));
        return indexed;
    }

    private static Map<String, ShaderUniformBlockBinding> indexedBlocks(
            List<ShaderUniformBlockBinding> uniformBlocks
    ) {
        Map<String, ShaderUniformBlockBinding> indexed = new LinkedHashMap<>();
        uniformBlocks.forEach(block -> indexed.putIfAbsent(block.name(), block));
        return indexed;
    }

    private static void rejectCrossKindNames(
            Map<String, ShaderSamplerBinding> samplers,
            Map<String, ShaderUniformBlockBinding> uniformBlocks
    ) {
        for (String name : samplers.keySet()) {
            if (uniformBlocks.containsKey(name)) {
                throw new ShaderBindingException("Binding " + name + " is both a sampler and a uniform block");
            }
        }
    }
}
