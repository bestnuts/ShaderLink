package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.pipeline.RenderPass;
import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PipelineRegistryImplTest {

    @Test
    void registersAndRetrievesPipeline() {
        PipelineRegistryImpl registry = new PipelineRegistryImpl();
        ShaderPipeline pipeline = new TestPipeline("shaderlink:main");

        registry.register(pipeline);

        assertSame(pipeline, registry.get("shaderlink:main"));
    }

    @Test
    void rejectsDuplicatePipelineIds() {
        PipelineRegistryImpl registry = new PipelineRegistryImpl();
        registry.register(new TestPipeline("shaderlink:main"));

        assertThrows(
                IllegalStateException.class,
                () -> registry.register(new TestPipeline("shaderlink:main"))
        );
    }

    @Test
    void rejectsInvalidPipelineIds() {
        PipelineRegistryImpl registry = new PipelineRegistryImpl();

        assertThrows(NullPointerException.class, () -> registry.register(null));
        assertThrows(NullPointerException.class, () -> registry.register(new TestPipeline(null)));
        assertThrows(IllegalArgumentException.class, () -> registry.register(new TestPipeline(" ")));
    }

    @Test
    void returnsImmutableSnapshot() {
        PipelineRegistryImpl registry = new PipelineRegistryImpl();
        registry.register(new TestPipeline("shaderlink:first"));
        Collection<ShaderPipeline> snapshot = registry.pipelines();

        registry.register(new TestPipeline("shaderlink:second"));

        assertEquals(1, snapshot.size());
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        assertEquals(2, registry.pipelines().size());
    }

    @Test
    void atomicallyReplacesResourcePipelines() {
        PipelineRegistryImpl registry = new PipelineRegistryImpl();
        ShaderPipeline registered = new TestPipeline("shaderlink:main");
        ShaderPipeline resource = new TestPipeline("shaderlink:main");
        ShaderPipeline added = new TestPipeline("shaderlink:added");
        registry.register(registered);

        registry.replaceResources(List.of(resource, added));

        assertSame(resource, registry.get("shaderlink:main"));
        assertSame(added, registry.get("shaderlink:added"));
        assertEquals(List.of("shaderlink:added", "shaderlink:main"), registry.resourcePipelines().stream()
                .map(ShaderPipeline::id)
                .toList());

        registry.replaceResources(List.of());

        assertSame(registered, registry.get("shaderlink:main"));
        assertNull(registry.get("shaderlink:added"));
    }

    @Test
    void keepsPreviousResourcesWhenReplacementIsInvalid() {
        PipelineRegistryImpl registry = new PipelineRegistryImpl();
        ShaderPipeline current = new TestPipeline("shaderlink:current");
        registry.replaceResources(List.of(current));

        assertThrows(
                IllegalArgumentException.class,
                () -> registry.replaceResources(List.of(
                        new TestPipeline("shaderlink:duplicate"),
                        new TestPipeline("shaderlink:duplicate")
                ))
        );

        assertSame(current, registry.get("shaderlink:current"));
    }

    private record TestPipeline(String id) implements ShaderPipeline {

        @Override
        public List<RenderPass> passes() {
            return List.of();
        }
    }
}
