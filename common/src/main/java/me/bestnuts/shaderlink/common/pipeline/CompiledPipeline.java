package me.bestnuts.shaderlink.common.pipeline;

import java.util.List;
import java.util.Objects;

public record CompiledPipeline(
        PreparedPipeline prepared,
        List<CompiledRenderPass> passes
) implements AutoCloseable {

    public CompiledPipeline {
        Objects.requireNonNull(prepared, "prepared");
        passes = List.copyOf(Objects.requireNonNull(passes, "passes"));

        if (passes.size() != prepared.passes().size()) {
            throw new IllegalArgumentException("compiled pass count does not match its prepared pipeline");
        }
    }

    public String id() {
        return prepared.id();
    }

    @Override
    public void close() {
        RuntimeException failure = null;

        for (int index = passes.size() - 1; index >= 0; index--) {
            try {
                passes.get(index).close();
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
}
