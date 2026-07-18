package me.bestnuts.shaderlink.fabric.resource;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;
import me.bestnuts.shaderlink.common.pipeline.PipelineLoader;
import me.bestnuts.shaderlink.common.pipeline.PipelineCompiler;
import me.bestnuts.shaderlink.common.pipeline.PipelinePreparationException;
import me.bestnuts.shaderlink.common.pipeline.PipelinePreparer;
import me.bestnuts.shaderlink.common.pipeline.PipelineRegistryImpl;
import me.bestnuts.shaderlink.common.pipeline.PipelineRuntimeReloader;
import me.bestnuts.shaderlink.common.pipeline.UnsupportedRenderPassTypeException;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.common.pipeline.PreparedPipeline;
import me.bestnuts.shaderlink.common.pipeline.PreparedPipelineRegistry;
import me.bestnuts.shaderlink.common.backend.CompiledProgram;
import me.bestnuts.shaderlink.common.shader.ShaderSourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PipelineResourceReloadListenerTest {

    @Test
    void preparesAndAppliesCompleteResourceSnapshot() {
        PipelineRegistryImpl registry = new PipelineRegistryImpl();
        PreparedPipelineRegistry preparedRegistry = new PreparedPipelineRegistry();
        CompiledPipelineRegistry compiledRegistry = new CompiledPipelineRegistry();
        AtomicInteger reloads = new AtomicInteger();
        PipelineResourceReloadListener listener = listener(
                registry,
                preparedRegistry,
                compiledRegistry,
                reloads::incrementAndGet
        );
        TestResourceManager resources = new TestResourceManager(Map.ofEntries(
                Map.entry(resourceId("shaderlink/pipelines/first.json"), resource(pipeline("first"))),
                Map.entry(resourceId("shaderlink/pipelines/nested/second.json"), resource(pipeline("second"))),
                Map.entry(resourceId("shaderlink/ignored.json"), resource("invalid")),
                Map.entry(resourceId("shaders/core/fullscreen.vsh"), resource(vertexSource())),
                Map.entry(resourceId("shaders/core/first.fsh"), resource("void main() {}")),
                Map.entry(resourceId("shaders/core/second.fsh"), resource("void main() {}")),
                Map.entry(resourceId("shaders/include/common.glsl"), resource("vec4 included() { return vec4(1.0); }"))
        ));
        PreparableReloadListener.SharedState state = new PreparableReloadListener.SharedState(resources);

        PipelineReloadSnapshot prepared = listener.prepare(state);
        listener.apply(prepared, state);

        assertEquals(2, registry.pipelines().size());
        assertEquals("example:first", registry.get("example:first").id());
        assertEquals("example:nested/second", registry.get("example:nested/second").id());
        assertEquals(2, preparedRegistry.pipelines().size());
        assertEquals(2, compiledRegistry.pipelines().size());
        assertEquals(1, reloads.get());
        assertTrue(
                preparedRegistry.get("example:first")
                        .passes()
                        .getFirst()
                        .program()
                        .vertexSource()
                        .content()
                        .contains("vec4 included()")
        );
    }

    @Test
    void keepsPreviousPipelineWhenItsPreparationFails() {
        PipelineRegistryImpl registry = new PipelineRegistryImpl();
        PreparedPipelineRegistry preparedRegistry = new PreparedPipelineRegistry();
        CompiledPipelineRegistry compiledRegistry = new CompiledPipelineRegistry();
        PipelineResourceReloadListener listener = listener(registry, preparedRegistry, compiledRegistry);
        PreparableReloadListener.SharedState initialState = new PreparableReloadListener.SharedState(
                new TestResourceManager(Map.ofEntries(
                        Map.entry(resourceId("shaderlink/pipelines/current.json"), resource(pipeline("current"))),
                        Map.entry(resourceId("shaders/core/fullscreen.vsh"), resource("void main() {}")),
                        Map.entry(resourceId("shaders/core/current.fsh"), resource("void main() {}"))
                ))
        );
        listener.apply(listener.prepare(initialState), initialState);
        ShaderPipeline current = registry.get("example:current");
        PreparedPipeline preparedCurrent = preparedRegistry.get("example:current");
        me.bestnuts.shaderlink.common.pipeline.CompiledPipeline compiledCurrent =
                compiledRegistry.get("example:current");
        TestResourceManager resources = new TestResourceManager(Map.of(
                resourceId("shaderlink/pipelines/current.json"), resource(pipeline("current"))
        ));
        PreparableReloadListener.SharedState state = new PreparableReloadListener.SharedState(resources);

        listener.apply(listener.prepare(state), state);

        assertSame(current, registry.get("example:current"));
        assertSame(preparedCurrent, preparedRegistry.get("example:current"));
        assertSame(compiledCurrent, compiledRegistry.get("example:current"));
        assertEquals(1, registry.pipelines().size());
    }

    @Test
    void keepsPreviousPipelineWhenItsJsonCannotBeLoaded() {
        PipelineRegistryImpl registry = new PipelineRegistryImpl();
        PreparedPipelineRegistry preparedRegistry = new PreparedPipelineRegistry();
        CompiledPipelineRegistry compiledRegistry = new CompiledPipelineRegistry();
        PipelineResourceReloadListener listener = listener(registry, preparedRegistry, compiledRegistry);
        PreparableReloadListener.SharedState initialState = new PreparableReloadListener.SharedState(
                new TestResourceManager(Map.ofEntries(
                        Map.entry(resourceId("shaderlink/pipelines/current.json"), resource(pipeline("current"))),
                        Map.entry(resourceId("shaders/core/fullscreen.vsh"), resource("void main() {}")),
                        Map.entry(resourceId("shaders/core/current.fsh"), resource("void main() {}"))
                ))
        );
        listener.apply(listener.prepare(initialState), initialState);
        ShaderPipeline current = registry.get("example:current");
        PreparedPipeline preparedCurrent = preparedRegistry.get("example:current");
        me.bestnuts.shaderlink.common.pipeline.CompiledPipeline compiledCurrent =
                compiledRegistry.get("example:current");
        PreparableReloadListener.SharedState brokenState = new PreparableReloadListener.SharedState(
                new TestResourceManager(Map.of(
                        resourceId("shaderlink/pipelines/current.json"), resource("{invalid")
                ))
        );

        listener.apply(listener.prepare(brokenState), brokenState);

        assertSame(current, registry.get("example:current"));
        assertSame(preparedCurrent, preparedRegistry.get("example:current"));
        assertSame(compiledCurrent, compiledRegistry.get("example:current"));
    }

    @Test
    void skipsNewPipelineWithUnsupportedRenderType() {
        PipelineRegistryImpl registry = new PipelineRegistryImpl();
        PreparedPipelineRegistry preparedRegistry = new PreparedPipelineRegistry();
        CompiledPipelineRegistry compiledRegistry = new CompiledPipelineRegistry();
        PipelineResourceReloadListener listener = listener(registry, preparedRegistry, compiledRegistry);
        TestResourceManager resources = new TestResourceManager(Map.of(
                resourceId("shaderlink/pipelines/entity.json"), resource(pipeline("entity", "entity"))
        ));
        PreparableReloadListener.SharedState state = new PreparableReloadListener.SharedState(resources);

        listener.apply(listener.prepare(state), state);

        assertTrue(registry.pipelines().isEmpty());
        assertTrue(preparedRegistry.pipelines().isEmpty());
        assertTrue(compiledRegistry.pipelines().isEmpty());
    }

    @Test
    void preparesTerrainWhenItsExecutorIsAvailable() {
        PipelineRegistryImpl registry = new PipelineRegistryImpl();
        PreparedPipelineRegistry preparedRegistry = new PreparedPipelineRegistry();
        CompiledPipelineRegistry compiledRegistry = new CompiledPipelineRegistry();
        PipelineResourceReloadListener listener = listener(
                registry,
                preparedRegistry,
                compiledRegistry,
                Set.of(RenderPassType.FULLSCREEN, RenderPassType.TERRAIN)
        );
        TestResourceManager resources = new TestResourceManager(Map.ofEntries(
                Map.entry(resourceId("shaderlink/pipelines/terrain.json"), resource(pipeline("terrain", "terrain"))),
                Map.entry(resourceId("shaders/core/fullscreen.vsh"), resource("void main() {}")),
                Map.entry(resourceId("shaders/core/terrain.fsh"), resource("void main() {}"))
        ));
        PreparableReloadListener.SharedState state = new PreparableReloadListener.SharedState(resources);

        listener.apply(listener.prepare(state), state);

        assertEquals(RenderPassType.TERRAIN, registry.get("example:terrain").passes().getFirst().type());
        assertEquals(1, preparedRegistry.pipelines().size());
        assertEquals(1, compiledRegistry.pipelines().size());
    }

    @Test
    void emptyResourceSetClearsOnlyResourceSnapshot() {
        PipelineRegistryImpl registry = new PipelineRegistryImpl();
        PreparedPipelineRegistry preparedRegistry = new PreparedPipelineRegistry();
        CompiledPipelineRegistry compiledRegistry = new CompiledPipelineRegistry();
        ShaderPipeline registered = new PipelineLoader().load(
                "example:registered",
                new java.io.StringReader(pipeline("registered"))
        );
        ShaderPipeline resource = new PipelineLoader().load(
                "example:resource",
                new java.io.StringReader(pipeline("resource"))
        );
        registry.register(registered);
        registry.replaceResources(List.of(resource));
        PipelineResourceReloadListener listener = listener(registry, preparedRegistry, compiledRegistry);
        PreparableReloadListener.SharedState state = new PreparableReloadListener.SharedState(
                new TestResourceManager(Map.of(
                        resourceId("shaders/core/fullscreen.vsh"), resource("void main() {}"),
                        resourceId("shaders/core/registered.fsh"), resource("void main() {}")
                ))
        );

        listener.apply(listener.prepare(state), state);

        assertSame(registered, registry.get("example:registered"));
        assertNull(registry.get("example:resource"));
        assertEquals(1, preparedRegistry.pipelines().size());
        assertEquals(1, compiledRegistry.pipelines().size());
        assertEquals("example:registered", preparedRegistry.pipelines().getFirst().id());
    }

    private PipelineResourceReloadListener listener(
            PipelineRegistryImpl registry,
            PreparedPipelineRegistry preparedRegistry,
            CompiledPipelineRegistry compiledRegistry
    ) {
        return listener(registry, preparedRegistry, compiledRegistry, () -> {
        });
    }

    private PipelineResourceReloadListener listener(
            PipelineRegistryImpl registry,
            PreparedPipelineRegistry preparedRegistry,
            CompiledPipelineRegistry compiledRegistry,
            Runnable reloadSuccess
    ) {
        return listener(
                registry,
                preparedRegistry,
                compiledRegistry,
                Set.of(RenderPassType.FULLSCREEN),
                reloadSuccess
        );
    }

    private PipelineResourceReloadListener listener(
            PipelineRegistryImpl registry,
            PreparedPipelineRegistry preparedRegistry,
            CompiledPipelineRegistry compiledRegistry,
            Set<RenderPassType> supportedTypes
    ) {
        return listener(registry, preparedRegistry, compiledRegistry, supportedTypes, () -> {
        });
    }

    private PipelineResourceReloadListener listener(
            PipelineRegistryImpl registry,
            PreparedPipelineRegistry preparedRegistry,
            CompiledPipelineRegistry compiledRegistry,
            Set<RenderPassType> supportedTypes,
            Runnable reloadSuccess
    ) {
        PipelineRuntimeReloader runtimeReloader = new PipelineRuntimeReloader(
                new PipelineCompiler(renderPass -> new TestCompiledProgram()),
                registry,
                preparedRegistry,
                compiledRegistry
        );
        return new PipelineResourceReloadListener(
                new PipelineResourceLoader(new PipelineLoader()),
                new PipelineResourcePreparer(supportedTypes),
                registry,
                preparedRegistry,
                runtimeReloader,
                reloadSuccess
        );
    }

    private Identifier resourceId(String path) {
        return Identifier.fromNamespaceAndPath("example", path);
    }

    private Resource resource(String content) {
        return new Resource(
                null,
                () -> new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8))
        );
    }

    private String pipeline(String name) {
        return pipeline(name, "fullscreen");
    }

    private String pipeline(String name, String type) {
        return """
                {"passes":[{
                  "name":"%s",
                  "type":"%s",
                  "vertex":"example:shaders/core/fullscreen.vsh",
                  "fragment":"example:shaders/core/%s.fsh"
                }]}
                """.formatted(name, type, name);
    }

    private String vertexSource() {
        return """
                #version 150
                #moj_import <example:common.glsl>
                void main() {}
                """;
    }

    private record TestResourceManager(Map<Identifier, Resource> resources) implements ResourceManager {

        @Override
        public Optional<Resource> getResource(Identifier identifier) {
            return Optional.ofNullable(resources.get(identifier));
        }

        @Override
        public Set<String> getNamespaces() {
            return Set.of("example");
        }

        @Override
        public List<Resource> getResourceStack(Identifier identifier) {
            Resource resource = resources.get(identifier);
            return resource == null ? List.of() : List.of(resource);
        }

        @Override
        public Map<Identifier, Resource> listResources(String path, Predicate<Identifier> filter) {
            return resources.entrySet().stream()
                    .filter(entry -> entry.getKey().getPath().startsWith(path))
                    .filter(entry -> filter.test(entry.getKey()))
                    .collect(java.util.stream.Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
        }

        @Override
        public Map<Identifier, List<Resource>> listResourceStacks(String path, Predicate<Identifier> filter) {
            return Map.of();
        }

        @Override
        public Stream<PackResources> listPacks() {
            return Stream.empty();
        }
    }

    private static final class TestCompiledProgram implements CompiledProgram {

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
