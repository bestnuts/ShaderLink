package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;
import me.bestnuts.shaderlink.common.backend.CompiledProgram;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PipelineRuntimeReloaderTest {

    @Test
    void commitsCompleteCompiledSnapshotAndClosesPreviousPrograms() {
        List<TestProgram> programs = new ArrayList<>();
        RuntimeFixture fixture = fixture(pass -> {
            TestProgram program = new TestProgram();
            programs.add(program);
            return program;
        });
        PreparedPipeline first = PipelineCompilerTest.prepared("example:first", "main");
        PreparedPipeline second = PipelineCompilerTest.prepared("example:second", "main");

        fixture.reloader.reload(List.of(first.definition()), List.of(first));
        fixture.reloader.reload(List.of(second.definition()), List.of(second));

        assertEquals("example:second", fixture.definitions.pipelines().iterator().next().id());
        assertSame(second, fixture.prepared.get("example:second"));
        assertEquals("example:second", fixture.compiled.pipelines().getFirst().id());
        assertFalse(programs.getFirst().isValid());
        assertTrue(programs.get(1).isValid());
    }

    @Test
    void restoresPreviousGpuSnapshotWhenNewCompilationFails() {
        List<TestProgram> programs = new ArrayList<>();
        RuntimeFixture fixture = fixture(pass -> {
            if (pass.definition().name().equals("broken")) {
                throw new IllegalStateException("broken shader");
            }
            TestProgram program = new TestProgram();
            programs.add(program);
            return program;
        });
        PreparedPipeline current = PipelineCompilerTest.prepared("example:current", "main");
        PreparedPipeline broken = PipelineCompilerTest.prepared("example:broken", "broken");
        fixture.reloader.reload(List.of(current.definition()), List.of(current));
        CompiledPipeline stale = fixture.compiled.get("example:current");

        assertThrows(
                PipelineCompilationException.class,
                () -> fixture.reloader.reload(List.of(broken.definition()), List.of(broken))
        );

        assertSame(current.definition(), fixture.definitions.get("example:current"));
        assertSame(current, fixture.prepared.get("example:current"));
        assertEquals("example:current", fixture.compiled.pipelines().getFirst().id());
        assertFalse(stale.passes().getFirst().program().isValid());
        assertTrue(fixture.compiled.get("example:current").passes().getFirst().program().isValid());
        assertEquals(2, programs.size());
    }

    @Test
    void commitsSuccessfulPipelineAndRetainsOnlyFailedPipeline() {
        List<TestProgram> programs = new ArrayList<>();
        RuntimeFixture fixture = fixture(pass -> {
            if (pass.definition().name().equals("broken")) {
                throw new IllegalStateException("broken shader");
            }
            TestProgram program = new TestProgram();
            programs.add(program);
            return program;
        });
        PreparedPipeline first = PipelineCompilerTest.prepared("example:first", "initial_first");
        PreparedPipeline second = PipelineCompilerTest.prepared("example:second", "initial_second");
        fixture.reloader.reload(
                List.of(first.definition(), second.definition()),
                List.of(first, second)
        );
        CompiledPipeline previousFirst = fixture.compiled.get("example:first");
        CompiledPipeline previousSecond = fixture.compiled.get("example:second");
        PreparedPipeline updatedFirst = PipelineCompilerTest.prepared("example:first", "updated_first");
        PreparedPipeline brokenSecond = PipelineCompilerTest.prepared("example:second", "broken");

        PipelineReloadResult result = fixture.reloader.reloadIsolated(
                List.of(updatedFirst.definition(), brokenSecond.definition()),
                List.of(updatedFirst, brokenSecond),
                List.of()
        );

        assertEquals(java.util.Set.of("example:second"), result.failures().keySet());
        assertSame(updatedFirst, fixture.prepared.get("example:first"));
        assertSame(second, fixture.prepared.get("example:second"));
        assertFalse(previousFirst.passes().getFirst().program().isValid());
        assertSame(previousSecond, fixture.compiled.get("example:second"));
        assertTrue(previousSecond.passes().getFirst().program().isValid());
        assertEquals("updated_first", fixture.compiled.get("example:first")
                .passes().getFirst().prepared().definition().name());
    }

    private RuntimeFixture fixture(me.bestnuts.shaderlink.common.backend.RenderBackend backend) {
        PipelineRegistryImpl definitions = new PipelineRegistryImpl();
        PreparedPipelineRegistry prepared = new PreparedPipelineRegistry();
        CompiledPipelineRegistry compiled = new CompiledPipelineRegistry();
        PipelineRuntimeReloader reloader = new PipelineRuntimeReloader(
                new PipelineCompiler(backend),
                definitions,
                prepared,
                compiled
        );
        return new RuntimeFixture(reloader, definitions, prepared, compiled);
    }

    private record RuntimeFixture(
            PipelineRuntimeReloader reloader,
            PipelineRegistryImpl definitions,
            PreparedPipelineRegistry prepared,
            CompiledPipelineRegistry compiled
    ) {
    }

    private static final class TestProgram implements CompiledProgram {

        private boolean valid = true;

        @Override
        public boolean isValid() {
            return valid;
        }

        @Override
        public void close() {
            valid = false;
        }
    }
}
