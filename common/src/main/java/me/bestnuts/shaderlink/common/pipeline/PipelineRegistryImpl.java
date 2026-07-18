package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.pipeline.PipelineRegistry;
import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

public final class PipelineRegistryImpl implements PipelineRegistry {

    private final Map<String, ShaderPipeline> registeredPipelines = new ConcurrentHashMap<>();
    private final AtomicReference<Map<String, ShaderPipeline>> resourcePipelines = new AtomicReference<>(Map.of());

    @Override
    public void register(ShaderPipeline pipeline) {
        ShaderPipeline registeredPipeline = Objects.requireNonNull(pipeline, "pipeline");
        String id = requireIdentifier(registeredPipeline.id());

        if (registeredPipelines.putIfAbsent(id, registeredPipeline) != null) {
            throw new IllegalStateException("Pipeline already registered: " + id);
        }
    }

    @Override
    public @Nullable ShaderPipeline get(String id) {
        String identifier = requireIdentifier(id);
        ShaderPipeline resourcePipeline = resourcePipelines.get().get(identifier);
        return resourcePipeline != null ? resourcePipeline : registeredPipelines.get(identifier);
    }

    @Override
    public Collection<ShaderPipeline> pipelines() {
        return activePipelines(resourcePipelines.get());
    }

    public void replaceResources(Collection<? extends ShaderPipeline> pipelines) {
        resourcePipelines.set(resourceSnapshot(pipelines));
    }

    public Collection<ShaderPipeline> resourcePipelines() {
        return resourcePipelines.get().values().stream()
                .sorted(Comparator.comparing(ShaderPipeline::id))
                .toList();
    }

    public Collection<ShaderPipeline> previewResources(Collection<? extends ShaderPipeline> pipelines) {
        return activePipelines(resourceSnapshot(pipelines));
    }

    private Collection<ShaderPipeline> activePipelines(Map<String, ShaderPipeline> resources) {
        Map<String, ShaderPipeline> activePipelines = new HashMap<>(registeredPipelines);
        activePipelines.putAll(resources);
        return activePipelines.values().stream()
                .sorted(Comparator.comparing(ShaderPipeline::id))
                .toList();
    }

    private Map<String, ShaderPipeline> resourceSnapshot(Collection<? extends ShaderPipeline> pipelines) {
        Collection<? extends ShaderPipeline> replacements = Objects.requireNonNull(pipelines, "pipelines");
        Map<String, ShaderPipeline> snapshot = new HashMap<>();

        for (ShaderPipeline pipeline : replacements) {
            ShaderPipeline replacement = Objects.requireNonNull(pipeline, "pipeline");
            String id = requireIdentifier(replacement.id());

            if (snapshot.putIfAbsent(id, replacement) != null) {
                throw new IllegalArgumentException("Duplicate resource pipeline: " + id);
            }
        }

        return Map.copyOf(snapshot);
    }

    private static String requireIdentifier(String value) {
        String identifier = Objects.requireNonNull(value, "pipeline id");
        if (identifier.isBlank()) {
            throw new IllegalArgumentException("pipeline id must not be blank");
        }
        return identifier;
    }
}
