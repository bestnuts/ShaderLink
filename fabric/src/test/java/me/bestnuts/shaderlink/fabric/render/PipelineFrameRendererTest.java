package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.Optional;

import static me.bestnuts.shaderlink.fabric.render.FullscreenPipelineExecutorTest.pass;
import static me.bestnuts.shaderlink.fabric.render.FullscreenPipelineExecutorTest.pipeline;
import static me.bestnuts.shaderlink.fabric.render.RenderTargetTestSupport.target;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class PipelineFrameRendererTest {

    @Test
    void executesCurrentCompiledSnapshot() {
        CompiledPipelineRegistry registry = new CompiledPipelineRegistry();
        registry.replace(List.of(pipeline("shaderlink:test", pass("first", BlendMode.OPAQUE, 0))));
        AtomicInteger executions = new AtomicInteger();
        AtomicReference<Object> receivedTarget = new AtomicReference<>();
        PipelineFrameRenderer renderer = new PipelineFrameRenderer(
                registry,
                (pipelines, renderTarget) -> {
                    executions.incrementAndGet();
                    assertEquals(1, pipelines.size());
                    receivedTarget.set(renderTarget);
                },
                exception -> {
                }
        );
        RenderTargetTestSupport.TestRenderTarget main = target("main", 320, 180);

        renderer.render(main);

        assertEquals(1, executions.get());
        assertSame(main, receivedTarget.get());
    }

    @Test
    void disablesAfterFailureAndRetriesOnlyAfterReset() {
        CompiledPipelineRegistry registry = new CompiledPipelineRegistry();
        registry.replace(List.of(pipeline("shaderlink:test", pass("first", BlendMode.OPAQUE, 0))));
        AtomicInteger executions = new AtomicInteger();
        List<RuntimeException> failures = new ArrayList<>();
        PipelineFrameRenderer renderer = new PipelineFrameRenderer(
                registry,
                (pipelines, target) -> {
                    executions.incrementAndGet();
                    throw new IllegalStateException("render failed");
                },
                failures::add
        );

        renderer.render(target("main", 320, 180));
        renderer.render(target("main", 320, 180));
        renderer.reset();
        renderer.render(target("main", 320, 180));

        assertEquals(2, executions.get());
        assertEquals(2, failures.size());
    }

    @Test
    void ignoresReentrantAndEmptyFrameCalls() {
        CompiledPipelineRegistry registry = new CompiledPipelineRegistry();
        AtomicInteger executions = new AtomicInteger();
        AtomicReference<PipelineFrameRenderer> reference = new AtomicReference<>();
        PipelineFrameRenderer renderer = new PipelineFrameRenderer(
                registry,
                (pipelines, target) -> {
                    executions.incrementAndGet();
                    reference.get().render(target);
                },
                exception -> {
                }
        );
        reference.set(renderer);

        renderer.render(target("main", 320, 180));
        registry.replace(List.of(pipeline("shaderlink:test", pass("first", BlendMode.OPAQUE, 0))));
        renderer.render(target("main", 320, 180));

        assertEquals(1, executions.get());
    }

    @Test
    void dispatchesFullscreenAndTerrainIndependently() {
        CompiledPipelineRegistry registry = new CompiledPipelineRegistry();
        registry.replace(List.of(pipeline(
                "shaderlink:test",
                pass("terrain", RenderPassType.TERRAIN, BlendMode.OPAQUE, 0),
                pass(
                        "translucent_terrain",
                        RenderPassType.TERRAIN,
                        Optional.of(WorldRenderStage.AFTER_TRANSLUCENT_TERRAIN),
                        BlendMode.OPAQUE,
                        0
                ),
                pass("fullscreen", RenderPassType.FULLSCREEN, BlendMode.OPAQUE, 0)
        )));
        List<String> executed = new ArrayList<>();
        RenderPassExecutorRegistry executors = new RenderPassExecutorRegistry()
                .registerExecutor(
                        RenderPassType.FULLSCREEN,
                        (passes, target) -> passes.forEach(pass -> executed.add(
                                pass.pass().prepared().definition().name()
                        ))
                )
                .registerExecutor(
                        RenderPassType.TERRAIN,
                        (passes, target) -> passes.forEach(pass -> executed.add(
                                pass.pass().prepared().definition().name()
                        ))
                )
                .registerWorldStageExecutor(
                        (passes, target) -> passes.forEach(pass -> executed.add(
                                pass.pass().prepared().definition().name()
                        ))
                );
        PipelineFrameRenderer renderer = new PipelineFrameRenderer(registry, executors);
        RenderTargetTestSupport.TestRenderTarget target = target("main", 320, 180);

        renderer.renderTerrain(target);
        renderer.renderTerrain(WorldRenderStage.AFTER_TRANSLUCENT_TERRAIN, target);
        renderer.render(target);

        assertEquals(List.of("terrain", "translucent_terrain", "fullscreen"), executed);
    }

    @Test
    void isolatesFailuresBetweenRenderStages() {
        CompiledPipelineRegistry registry = new CompiledPipelineRegistry();
        registry.replace(List.of(pipeline(
                "shaderlink:test",
                pass("terrain", RenderPassType.TERRAIN, BlendMode.OPAQUE, 0),
                pass("fullscreen", RenderPassType.FULLSCREEN, BlendMode.OPAQUE, 0)
        )));
        AtomicInteger fullscreenExecutions = new AtomicInteger();
        AtomicInteger terrainExecutions = new AtomicInteger();
        RenderPassExecutorRegistry executors = new RenderPassExecutorRegistry()
                .registerExecutor(
                        RenderPassType.FULLSCREEN,
                        (passes, target) -> fullscreenExecutions.incrementAndGet()
                )
                .registerExecutor(
                        RenderPassType.TERRAIN,
                        (passes, target) -> {
                            if (!passes.isEmpty()) {
                                terrainExecutions.incrementAndGet();
                                throw new IllegalStateException("terrain failed");
                            }
                        }
                )
                .registerWorldStageExecutor((passes, target) -> {
                    if (!passes.isEmpty()) {
                        terrainExecutions.incrementAndGet();
                        throw new IllegalStateException("terrain failed");
                    }
                });
        PipelineFrameRenderer renderer = new PipelineFrameRenderer(registry, executors);
        RenderTargetTestSupport.TestRenderTarget target = target("main", 320, 180);

        renderer.renderTerrain(target);
        renderer.renderTerrain(target);
        renderer.render(target);

        assertEquals(1, terrainExecutions.get());
        assertEquals(1, fullscreenExecutions.get());
    }
}
