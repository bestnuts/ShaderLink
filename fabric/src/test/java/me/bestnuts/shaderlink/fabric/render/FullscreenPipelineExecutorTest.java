package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.RenderPass;
import me.bestnuts.shaderlink.api.pipeline.RenderPassDefinition;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.ShaderPipelineDefinition;
import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import me.bestnuts.shaderlink.api.shader.ShaderProgramDefinition;
import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.common.backend.CompiledProgram;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipeline;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.common.pipeline.PreparedPipeline;
import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;
import me.bestnuts.shaderlink.common.pipeline.PreparedShaderProgram;
import me.bestnuts.shaderlink.common.shader.ShaderSource;
import me.bestnuts.shaderlink.common.shader.ShaderStage;
import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;
import me.bestnuts.shaderlink.fabric.binding.PassBindings;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static me.bestnuts.shaderlink.fabric.render.RenderTargetTestSupport.target;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FullscreenPipelineExecutorTest {

    @Test
    void sortsPassesAndAlternatesTargetsWithoutOverwritingBlendInput() {
        Fixture fixture = new Fixture();
        CompiledPipeline pipeline = pipeline(
                "shaderlink:test",
                pass("late", BlendMode.OPAQUE, 20),
                pass("early", BlendMode.OPAQUE, 0),
                pass("blend", BlendMode.ALPHA, 10)
        );

        fixture.executor.execute(List.of(pipeline), fixture.main);

        assertEquals(List.of(
                "draw:early>ShaderLink ping",
                "copy:ShaderLink ping>ShaderLink pong",
                "draw:blend>ShaderLink pong",
                "draw:late>ShaderLink ping",
                "copy:ShaderLink ping>main"
        ), fixture.device.operations);
        assertEquals(List.of("main", "ShaderLink ping", "ShaderLink pong"), fixture.bindings.inputs);
    }

    @Test
    void usesPipelineIdAsStableTieBreaker() {
        Fixture fixture = new Fixture();

        fixture.executor.execute(List.of(
                pipeline("shaderlink:z", pass("z", BlendMode.OPAQUE, 0)),
                pipeline("shaderlink:a", pass("a", BlendMode.OPAQUE, 0))
        ), fixture.main);

        assertEquals(List.of(
                "draw:a>ShaderLink ping",
                "draw:z>ShaderLink pong",
                "copy:ShaderLink pong>main"
        ), fixture.device.operations);
    }

    @Test
    void leavesTargetAndFrameStateUntouchedWhenNoPassExists() {
        Fixture fixture = new Fixture();

        fixture.executor.execute(List.of(), fixture.main);

        assertEquals(List.of(), fixture.device.operations);
        assertEquals(List.of(), fixture.bindings.inputs);
        assertEquals(0, fixture.createdTargets);
    }

    @Test
    void copiesWorldStageInputBeforeOpaqueColorWrite() {
        Fixture fixture = new Fixture();
        CompiledPipeline pipeline = pipeline(
                "shaderlink:terrain",
                pass("terrain", RenderPassType.TERRAIN, BlendMode.OPAQUE, 0)
        );

        fixture.executor.executeScheduled(
                new RenderPassScheduler().schedule(List.of(pipeline), RenderPassType.TERRAIN),
                fixture.main
        );

        assertEquals(List.of(
                "copy:main>ShaderLink ping",
                "draw:terrain>ShaderLink ping",
                "copy:ShaderLink ping>main"
        ), fixture.device.operations);
        assertEquals(List.of("main"), fixture.bindings.inputs);
    }

    @Test
    void doesNotPublishPartialOutputAfterDrawFailure() {
        Fixture fixture = new Fixture();
        fixture.device.failurePass = "blend";
        CompiledPipeline pipeline = pipeline(
                "shaderlink:test",
                pass("first", BlendMode.OPAQUE, 0),
                pass("blend", BlendMode.ALPHA, 1)
        );

        assertThrows(IllegalStateException.class, () -> fixture.executor.execute(List.of(pipeline), fixture.main));

        assertEquals(List.of(
                "draw:first>ShaderLink ping",
                "copy:ShaderLink ping>ShaderLink pong",
                "draw:blend>ShaderLink pong"
        ), fixture.device.operations);
    }

    static RenderPass pass(String name, BlendMode blendMode, int priority) {
        return pass(name, RenderPassType.FULLSCREEN, blendMode, priority);
    }

    static RenderPass pass(
            String name,
            RenderPassType type,
            BlendMode blendMode,
            int priority
    ) {
        return pass(name, type, type.worldStage(), blendMode, priority);
    }

    static RenderPass pass(
            String name,
            RenderPassType type,
            Optional<WorldRenderStage> worldStage,
            BlendMode blendMode,
            int priority
    ) {
        ShaderResource vertex = ShaderResource.parse("shaderlink:" + name + ".vsh");
        ShaderResource fragment = ShaderResource.parse("shaderlink:" + name + ".fsh");
        return new RenderPassDefinition(
                name,
                type,
                worldStage,
                new ShaderProgramDefinition(vertex, fragment),
                blendMode,
                priority
        );
    }

    static CompiledPipeline pipeline(String id, RenderPass... passes) {
        List<RenderPass> definitions = List.of(passes);
        List<PreparedRenderPass> preparedPasses = definitions.stream()
                .map(FullscreenPipelineExecutorTest::prepare)
                .toList();
        PreparedPipeline prepared = new PreparedPipeline(
                new ShaderPipelineDefinition(id, definitions),
                preparedPasses
        );
        List<CompiledRenderPass> compiledPasses = preparedPasses.stream()
                .map(pass -> new CompiledRenderPass(pass, new TestProgram()))
                .toList();
        return new CompiledPipeline(prepared, compiledPasses);
    }

    private static PreparedRenderPass prepare(RenderPass pass) {
        return new PreparedRenderPass(
                pass,
                new PreparedShaderProgram(
                        pass.program(),
                        new ShaderSource(pass.program().vertexShader(), ShaderStage.VERTEX, "void main() {}"),
                        new ShaderSource(pass.program().fragmentShader(), ShaderStage.FRAGMENT, "void main() {}"),
                        ShaderBindings.EMPTY
                )
        );
    }

    private static String name(RenderTarget target) {
        return ((RenderTargetTestSupport.TestRenderTarget) target).name();
    }

    private static final class Fixture {

        private final RenderTargetTestSupport.TestRenderTarget main = target("main", 320, 180);
        private final TestBindings bindings = new TestBindings();
        private final TestDevice device = new TestDevice();
        private int createdTargets;
        private final FullscreenPipelineExecutor executor = new FullscreenPipelineExecutor(
                new IntermediateRenderTargetPool((label, width, height, format) -> {
                    createdTargets++;
                    return target(label, width, height, format);
                }),
                bindings,
                device
        );
    }

    private static final class TestBindings implements PassBindingProvider {

        private final List<String> inputs = new ArrayList<>();
        @Override
        public PassBindings create(
                CompiledRenderPass pass,
                RenderTarget input,
                RenderTarget depthSource
        ) {
            inputs.add(name(input));
            return new PassBindings(Map.of(), Map.of());
        }
    }

    private static final class TestDevice implements FullscreenPassDevice {

        private final List<String> operations = new ArrayList<>();
        private String failurePass;

        @Override
        public void draw(CompiledRenderPass pass, RenderTarget output, PassBindings bindings) {
            String passName = pass.prepared().definition().name();
            operations.add("draw:" + passName + ">" + name(output));
            if (passName.equals(failurePass)) {
                throw new IllegalStateException("draw failed");
            }
        }

        @Override
        public void copy(RenderTarget source, RenderTarget destination) {
            operations.add("copy:" + name(source) + ">" + name(destination));
        }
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
