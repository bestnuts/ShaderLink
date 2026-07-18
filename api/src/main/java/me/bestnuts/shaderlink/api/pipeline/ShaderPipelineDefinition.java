package me.bestnuts.shaderlink.api.pipeline;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

public record ShaderPipelineDefinition(
        String id,
        List<RenderPass> passes
) implements ShaderPipeline {

    private static final Pattern IDENTIFIER = Pattern.compile("[a-z0-9_.-]+:[a-z0-9/._-]+");

    public ShaderPipelineDefinition {
        id = requireIdentifier(id);
        passes = List.copyOf(Objects.requireNonNull(passes, "passes"));

        if (passes.isEmpty()) {
            throw new IllegalArgumentException("pipeline must declare at least one pass");
        }

        Set<String> passNames = new HashSet<>();
        for (RenderPass pass : passes) {
            if (!passNames.add(pass.name())) {
                throw new IllegalArgumentException("duplicate render pass: " + pass.name());
            }
        }
    }

    private static String requireIdentifier(String value) {
        String identifier = Objects.requireNonNull(value, "id");
        if (!IDENTIFIER.matcher(identifier).matches()) {
            throw new IllegalArgumentException("invalid pipeline id: " + identifier);
        }
        return identifier;
    }
}
