package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.RenderPassDefinition;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.ShaderPipelineDefinition;
import me.bestnuts.shaderlink.api.shader.ShaderProgramDefinition;
import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.common.backend.CompiledProgram;
import me.bestnuts.shaderlink.common.shader.ShaderSourceLoader;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PipelineCompilerTest {

    @Test
    void compilesEveryPreparedPass() {
        AtomicInteger compilations = new AtomicInteger();
        PipelineCompiler compiler = new PipelineCompiler(pass -> {
            compilations.incrementAndGet();
            return new TestProgram(true);
        });
        PreparedPipeline pipeline = prepared("example:main", "first", "second");

        List<CompiledPipeline> compiled = compiler.compile(List.of(pipeline));

        assertEquals(2, compilations.get());
        assertEquals(2, compiled.getFirst().passes().size());
        assertTrue(compiled.getFirst().passes().getFirst().program().isValid());
    }

    @Test
    void closesPartialCompilationWhenBackendFails() {
        List<TestProgram> programs = new ArrayList<>();
        AtomicInteger compilations = new AtomicInteger();
        PipelineCompiler compiler = new PipelineCompiler(pass -> {
            if (compilations.incrementAndGet() == 2) {
                throw new IllegalStateException("compile failed");
            }
            TestProgram program = new TestProgram(true);
            programs.add(program);
            return program;
        });

        assertThrows(
                PipelineCompilationException.class,
                () -> compiler.compile(List.of(prepared("example:broken", "first", "second")))
        );

        assertFalse(programs.getFirst().isValid());
    }

    @Test
    void rejectsAndClosesInvalidBackendProgram() {
        TestProgram invalid = new TestProgram(false);
        PipelineCompiler compiler = new PipelineCompiler(pass -> invalid);

        assertThrows(
                PipelineCompilationException.class,
                () -> compiler.compile(List.of(prepared("example:invalid", "main")))
        );

        assertTrue(invalid.closed);
    }

    static PreparedPipeline prepared(String id, String... passNames) {
        List<RenderPassDefinition> passes = new ArrayList<>();

        for (String passName : passNames) {
            passes.add(new RenderPassDefinition(
                    passName,
                    RenderPassType.FULLSCREEN,
                    new ShaderProgramDefinition(
                            ShaderResource.parse("example:shaders/core/" + passName + ".vsh"),
                            ShaderResource.parse("example:shaders/core/" + passName + ".fsh")
                    ),
                    BlendMode.OPAQUE,
                    0
            ));
        }

        ShaderPipelineDefinition definition = new ShaderPipelineDefinition(id, List.copyOf(passes));
        return new PipelinePreparer(new ShaderSourceLoader(resource -> "void main() {}"))
                .prepare(List.of(definition))
                .getFirst();
    }

    static final class TestProgram implements CompiledProgram {

        private boolean valid;
        private boolean closed;

        TestProgram(boolean valid) {
            this.valid = valid;
        }

        @Override
        public boolean isValid() {
            return valid && !closed;
        }

        @Override
        public void close() {
            closed = true;
        }
    }
}
