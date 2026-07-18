package me.bestnuts.shaderlink.common.pipeline;

import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

public final class PreparedPipelineRegistry {

    private final AtomicReference<Map<String, PreparedPipeline>> pipelines = new AtomicReference<>(Map.of());

    public void replace(Collection<? extends PreparedPipeline> replacements) {
        Collection<? extends PreparedPipeline> preparedPipelines = Objects.requireNonNull(replacements, "pipelines");
        Map<String, PreparedPipeline> snapshot = new HashMap<>();

        for (PreparedPipeline pipeline : preparedPipelines) {
            PreparedPipeline preparedPipeline = Objects.requireNonNull(pipeline, "pipeline");
            if (snapshot.putIfAbsent(preparedPipeline.id(), preparedPipeline) != null) {
                throw new IllegalArgumentException("Duplicate prepared pipeline: " + preparedPipeline.id());
            }
        }

        pipelines.set(Map.copyOf(snapshot));
    }

    public @Nullable PreparedPipeline get(String id) {
        return pipelines.get().get(Objects.requireNonNull(id, "id"));
    }

    public List<PreparedPipeline> pipelines() {
        return pipelines.get().values().stream()
                .sorted(Comparator.comparing(PreparedPipeline::id))
                .toList();
    }
}
