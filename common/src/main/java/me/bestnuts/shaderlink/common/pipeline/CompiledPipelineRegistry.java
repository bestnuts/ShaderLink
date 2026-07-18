package me.bestnuts.shaderlink.common.pipeline;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

public final class CompiledPipelineRegistry implements AutoCloseable {

    private final AtomicReference<Map<String, CompiledPipeline>> pipelines = new AtomicReference<>(Map.of());

    public List<CompiledPipeline> replace(Collection<? extends CompiledPipeline> replacements) {
        Collection<? extends CompiledPipeline> compiledPipelines = Objects.requireNonNull(replacements, "pipelines");
        Map<String, CompiledPipeline> snapshot = new HashMap<>();

        for (CompiledPipeline pipeline : compiledPipelines) {
            CompiledPipeline compiledPipeline = Objects.requireNonNull(pipeline, "pipeline");
            if (snapshot.putIfAbsent(compiledPipeline.id(), compiledPipeline) != null) {
                throw new IllegalArgumentException("Duplicate compiled pipeline: " + compiledPipeline.id());
            }
        }

        return sorted(pipelines.getAndSet(Map.copyOf(snapshot)).values());
    }

    public @Nullable CompiledPipeline get(String id) {
        return pipelines.get().get(Objects.requireNonNull(id, "id"));
    }

    public List<CompiledPipeline> pipelines() {
        return sorted(pipelines.get().values());
    }

    @Override
    public void close() {
        closeAll(replace(List.of()));
    }

    public static void closeAll(Collection<? extends CompiledPipeline> pipelines) {
        RuntimeException failure = null;
        List<? extends CompiledPipeline> compiledPipelines = List.copyOf(pipelines);

        for (int index = compiledPipelines.size() - 1; index >= 0; index--) {
            try {
                compiledPipelines.get(index).close();
            } catch (RuntimeException exception) {
                if (failure == null) {
                    failure = exception;
                } else {
                    failure.addSuppressed(exception);
                }
            }
        }

        if (failure != null) {
            throw failure;
        }
    }

    private static List<CompiledPipeline> sorted(Collection<CompiledPipeline> pipelines) {
        List<CompiledPipeline> sorted = new ArrayList<>(pipelines);
        sorted.sort(Comparator.comparing(CompiledPipeline::id));
        return List.copyOf(sorted);
    }
}
