package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;

final class OpenGlRuntimeProgramCache implements AutoCloseable {

    private final Map<CompiledRenderPass, OpenGlRuntimeProgram> programs = new IdentityHashMap<>();

    OpenGlRuntimeProgram resolve(CompiledRenderPass pass) {
        CompiledRenderPass renderPass = Objects.requireNonNull(pass, "pass");
        return programs.computeIfAbsent(
                renderPass,
                current -> OpenGlRuntimeProgram.compile(current.prepared())
        );
    }

    void reset() {
        close();
    }

    @Override
    public void close() {
        RuntimeException failure = null;
        for (OpenGlRuntimeProgram program : programs.values()) {
            try {
                program.close();
            } catch (RuntimeException exception) {
                if (failure == null) {
                    failure = exception;
                } else {
                    failure.addSuppressed(exception);
                }
            }
        }
        programs.clear();
        if (failure != null) {
            throw failure;
        }
    }
}
