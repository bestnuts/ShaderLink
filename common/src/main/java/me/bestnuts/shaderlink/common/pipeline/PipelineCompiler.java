package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.common.backend.CompiledProgram;
import me.bestnuts.shaderlink.common.backend.RenderBackend;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

public final class PipelineCompiler {

    private final RenderBackend backend;

    public PipelineCompiler(RenderBackend backend) {
        this.backend = Objects.requireNonNull(backend, "backend");
    }

    public List<CompiledPipeline> compile(Collection<? extends PreparedPipeline> pipelines) {
        Collection<? extends PreparedPipeline> preparedPipelines = Objects.requireNonNull(pipelines, "pipelines");
        List<CompiledPipeline> compiledPipelines = new ArrayList<>(preparedPipelines.size());

        try {
            for (PreparedPipeline pipeline : preparedPipelines) {
                compiledPipelines.add(compile(Objects.requireNonNull(pipeline, "pipeline")));
            }
            return List.copyOf(compiledPipelines);
        } catch (RuntimeException exception) {
            closeAll(compiledPipelines, exception);
            throw exception;
        }
    }

    private CompiledPipeline compile(PreparedPipeline pipeline) {
        List<CompiledRenderPass> compiledPasses = new ArrayList<>(pipeline.passes().size());

        try {
            for (PreparedRenderPass pass : pipeline.passes()) {
                CompiledProgram program;

                try {
                    program = Objects.requireNonNull(backend.compile(pass), "compiled program");
                    if (!program.isValid()) {
                        program.close();
                        throw new IllegalStateException("backend returned an invalid program");
                    }
                } catch (RuntimeException exception) {
                    throw new PipelineCompilationException(pipeline.id(), pass.definition().name(), exception);
                }

                try {
                    compiledPasses.add(new CompiledRenderPass(pass, program));
                } catch (RuntimeException exception) {
                    try {
                        program.close();
                    } catch (RuntimeException closeFailure) {
                        exception.addSuppressed(closeFailure);
                    }
                    throw exception;
                }
            }

            return new CompiledPipeline(pipeline, compiledPasses);
        } catch (RuntimeException exception) {
            closeAll(compiledPasses, exception);
            throw exception;
        }
    }

    private static void closeAll(List<? extends AutoCloseable> resources, RuntimeException failure) {
        for (int index = resources.size() - 1; index >= 0; index--) {
            try {
                resources.get(index).close();
            } catch (Exception closeFailure) {
                failure.addSuppressed(closeFailure);
            }
        }
    }
}
