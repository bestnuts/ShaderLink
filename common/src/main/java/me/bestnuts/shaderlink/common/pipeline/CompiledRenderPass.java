package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.common.backend.CompiledProgram;

import java.util.Objects;

public record CompiledRenderPass(
        PreparedRenderPass prepared,
        CompiledProgram program
) implements AutoCloseable {

    public CompiledRenderPass {
        Objects.requireNonNull(prepared, "prepared");
        Objects.requireNonNull(program, "program");

        if (!program.isValid()) {
            throw new IllegalArgumentException("compiled program must be valid");
        }
    }

    @Override
    public void close() {
        program.close();
    }
}
