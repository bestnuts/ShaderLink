package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.RenderPassDefinition;
import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipeline;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static me.bestnuts.shaderlink.fabric.render.FullscreenPipelineExecutorTest.pass;
import static me.bestnuts.shaderlink.fabric.render.FullscreenPipelineExecutorTest.pipeline;
import static me.bestnuts.shaderlink.fabric.render.RenderTargetTestSupport.target;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RenderPassExecutorRegistryTest {

    @Test
    void filtersWorldPassesWhileAnExternalShaderPackIsActive() {
        List<String> executed = new ArrayList<>();
        RenderPassExecutorRegistry registry = new RenderPassExecutorRegistry(
                new RenderPassExecutionPolicy(() -> true)
        ).registerExecutor(
                RenderPassType.TERRAIN,
                (passes, target) -> passes.forEach(pass -> executed.add(
                        pass.pass().prepared().definition().name()
                ))
        );
        CompiledPipeline pipeline = pipeline(
                "shaderlink:blocked",
                pass("terrain", RenderPassType.TERRAIN, BlendMode.OPAQUE, 0)
        );

        registry.execute(RenderPassType.TERRAIN, List.of(pipeline), target("main", 320, 180));

        assertEquals(List.of(), executed);
    }

    @Test
    void dispatchesOnlyMatchingPassesInStableOrder() {
        List<String> executed = new ArrayList<>();
        RenderPassExecutorRegistry registry = new RenderPassExecutorRegistry().registerExecutor(
                RenderPassType.FULLSCREEN,
                (passes, target) -> passes.forEach(pass -> executed.add(pass.pass().prepared().definition().name()))
        );
        CompiledPipeline mixed = pipeline(
                "shaderlink:mixed",
                pass("entity", RenderPassType.ENTITY, BlendMode.OPAQUE, -10),
                pass("late", RenderPassType.FULLSCREEN, BlendMode.OPAQUE, 10),
                pass("early", RenderPassType.FULLSCREEN, BlendMode.OPAQUE, 0)
        );

        registry.execute(RenderPassType.FULLSCREEN, List.of(mixed), target("main", 320, 180));

        assertEquals(List.of("early", "late"), executed);
        assertEquals(List.of(RenderPassType.FULLSCREEN), registry.supportedTypes().stream().toList());
    }

    @Test
    void rejectsMissingAndDuplicateExecutors() {
        RenderPassExecutorRegistry registry = new RenderPassExecutorRegistry().registerExecutor(
                RenderPassType.FULLSCREEN,
                (passes, target) -> {
                }
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> registry.execute(RenderPassType.ENTITY, List.of(), target("main", 320, 180))
        );
        assertThrows(
                IllegalStateException.class,
                () -> registry.registerExecutor(RenderPassType.FULLSCREEN, (passes, target) -> {
                })
        );
    }

    @Test
    void dispatchesOnlyTerrainPassesAtRequestedStage() {
        List<String> executed = new ArrayList<>();
        RenderPassExecutorRegistry registry = new RenderPassExecutorRegistry().registerExecutor(
                RenderPassType.TERRAIN,
                (passes, target) -> passes.forEach(pass -> executed.add(pass.pass().prepared().definition().name()))
        );
        me.bestnuts.shaderlink.api.pipeline.RenderPass opaque = pass(
                "opaque",
                RenderPassType.TERRAIN,
                BlendMode.OPAQUE,
                0
        );
        me.bestnuts.shaderlink.api.pipeline.RenderPass translucent = new RenderPassDefinition(
                "translucent",
                RenderPassType.TERRAIN,
                Optional.of(WorldRenderStage.AFTER_TRANSLUCENT_TERRAIN),
                opaque.program(),
                BlendMode.OPAQUE,
                0
        );
        CompiledPipeline pipeline = pipeline("shaderlink:terrain", opaque, translucent);

        registry.execute(
                RenderPassType.TERRAIN,
                WorldRenderStage.AFTER_TRANSLUCENT_TERRAIN,
                List.of(pipeline),
                target("main", 320, 180)
        );

        assertEquals(List.of("translucent"), executed);
        assertThrows(
                IllegalArgumentException.class,
                () -> registry.execute(
                        RenderPassType.TERRAIN,
                        WorldRenderStage.AFTER_SKY,
                        List.of(pipeline),
                        target("main", 320, 180)
                )
        );
    }

    @Test
    void preservesPriorityAcrossTypesAtSameWorldStage() {
        List<String> executed = new ArrayList<>();
        RenderPassExecutorRegistry registry = new RenderPassExecutorRegistry().registerWorldStageExecutor(
                (passes, target) -> passes.forEach(pass -> executed.add(pass.pass().prepared().definition().name()))
        );
        CompiledPipeline pipeline = pipeline(
                "shaderlink:sky",
                pass("late_sky", RenderPassType.SKY, BlendMode.OPAQUE, 20),
                pass("early_stars", RenderPassType.STARS, BlendMode.OPAQUE, 0),
                pass("terrain", RenderPassType.TERRAIN, BlendMode.OPAQUE, -10)
        );

        registry.execute(
                WorldRenderStage.AFTER_SKY,
                List.of(pipeline),
                target("main", 320, 180)
        );

        assertEquals(List.of("early_stars", "late_sky"), executed);
        assertThrows(
                IllegalStateException.class,
                () -> registry.registerWorldStageExecutor((passes, target) -> {
                })
        );
    }

    @Test
    void exposesGeometrySupportWithoutScreenSpaceExecutor() {
        RenderPassExecutorRegistry registry = new RenderPassExecutorRegistry()
                .registerGeometryType(RenderPassType.ENTITY);

        assertEquals(List.of(RenderPassType.ENTITY), registry.supportedTypes().stream().toList());
        assertThrows(
                UnsupportedOperationException.class,
                () -> registry.execute(RenderPassType.ENTITY, List.of(), target("main", 320, 180))
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> registry.registerGeometryType(RenderPassType.FULLSCREEN)
        );
        assertThrows(
                IllegalStateException.class,
                () -> registry.registerGeometryType(RenderPassType.ENTITY)
        );
    }

    @Test
    void exposesUiSupportWithoutScreenSpaceExecutor() {
        RenderPassExecutorRegistry registry = new RenderPassExecutorRegistry()
                .registerUiType(RenderPassType.GUI)
                .registerUiType(RenderPassType.GUI_TEXTURED)
                .registerUiType(RenderPassType.TEXT);

        assertEquals(
                java.util.Set.of(RenderPassType.GUI, RenderPassType.GUI_TEXTURED, RenderPassType.TEXT),
                registry.supportedTypes()
        );
        assertThrows(
                UnsupportedOperationException.class,
                () -> registry.execute(RenderPassType.GUI, List.of(), target("main", 320, 180))
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> registry.registerUiType(RenderPassType.ENTITY)
        );
        assertThrows(
                IllegalStateException.class,
                () -> registry.registerUiType(RenderPassType.GUI)
        );
    }
}
