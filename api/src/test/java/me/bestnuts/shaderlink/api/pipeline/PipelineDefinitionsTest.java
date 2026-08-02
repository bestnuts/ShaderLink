package me.bestnuts.shaderlink.api.pipeline;

import me.bestnuts.shaderlink.api.shader.ShaderProgramDefinition;
import me.bestnuts.shaderlink.api.shader.ShaderResource;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PipelineDefinitionsTest {

    @Test
    void createsImmutablePipelineDefinition() {
        List<RenderPass> passes = new ArrayList<>(List.of(pass("main")));
        ShaderPipelineDefinition pipeline = new ShaderPipelineDefinition("shaderlink:main", passes);

        passes.clear();

        assertEquals(1, pipeline.passes().size());
        assertThrows(UnsupportedOperationException.class, () -> pipeline.passes().clear());
    }

    @Test
    void rejectsInvalidPipelineDefinitions() {
        assertThrows(IllegalArgumentException.class, () -> new ShaderPipelineDefinition("main", List.of(pass("main"))));
        assertThrows(IllegalArgumentException.class, () -> new ShaderPipelineDefinition("shaderlink:main", List.of()));
        assertThrows(
                IllegalArgumentException.class,
                () -> new ShaderPipelineDefinition("shaderlink:main", List.of(pass("same"), pass("same")))
        );
    }

    @Test
    void rejectsMissingProgramResources() {
        assertThrows(NullPointerException.class, () -> new ShaderProgramDefinition(
                null,
                ShaderResource.parse("shaderlink:shaders/core/main.fsh")
        ));
    }

    @Test
    void validatesWorldStageAgainstRenderType() {
        RenderPassDefinition translucentTerrain = new RenderPassDefinition(
                "terrain",
                RenderPassType.TERRAIN,
                Optional.of(WorldRenderStage.AFTER_TRANSLUCENT_TERRAIN),
                program(),
                BlendMode.OPAQUE,
                0
        );

        assertEquals(
                WorldRenderStage.AFTER_TRANSLUCENT_TERRAIN,
                translucentTerrain.worldStage().orElseThrow()
        );
        assertThrows(IllegalArgumentException.class, () -> new RenderPassDefinition(
                "fullscreen",
                RenderPassType.FULLSCREEN,
                Optional.of(WorldRenderStage.AFTER_OPAQUE_TERRAIN),
                program(),
                BlendMode.OPAQUE,
                0
        ));
        assertThrows(IllegalArgumentException.class, () -> new RenderPassDefinition(
                "terrain",
                RenderPassType.TERRAIN,
                Optional.of(WorldRenderStage.AFTER_SKY),
                program(),
                BlendMode.OPAQUE,
                0
        ));
    }

    @Test
    void validatesRenderStateAgainstRenderType() {
        RenderState blockState = new RenderState(
                DepthTest.EQUAL,
                true,
                true,
                ColorWriteMask.RGB,
                Set.of(BlockRenderLayer.CUTOUT)
        );
        RenderPassDefinition block = new RenderPassDefinition(
                "block",
                RenderPassType.BLOCK,
                Optional.empty(),
                program(),
                BlendMode.ALPHA,
                blockState,
                0
        );

        assertEquals(blockState, block.renderState());
        assertThrows(IllegalArgumentException.class, () -> new RenderPassDefinition(
                "fullscreen",
                RenderPassType.FULLSCREEN,
                Optional.empty(),
                program(),
                BlendMode.OPAQUE,
                blockState,
                0
        ));
    }

    @Test
    void validatesTextureMarkerChannels() {
        ItemTextureMarker marker = new ItemTextureMarker(0, 0, 0, 17, 20);

        assertEquals(true, marker.matches(0x12000000));
        assertEquals(false, marker.matches(0x10000000));
        assertThrows(IllegalArgumentException.class, () -> new ItemTextureMarker(256, 0, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new ItemTextureMarker(0, 0, 0, 20, 17));
    }

    private RenderPass pass(String name) {
        return new RenderPassDefinition(
                name,
                RenderPassType.FULLSCREEN,
                program(),
                BlendMode.OPAQUE,
                0
        );
    }

    private ShaderProgramDefinition program() {
        return new ShaderProgramDefinition(
                ShaderResource.parse("shaderlink:shaders/core/fullscreen.vsh"),
                ShaderResource.parse("shaderlink:shaders/core/main.fsh")
        );
    }
}
