package me.bestnuts.shaderlink.example;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.ShaderPipelineDefinition;
import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.common.pipeline.PipelineLoader;
import me.bestnuts.shaderlink.common.pipeline.PipelinePreparer;
import me.bestnuts.shaderlink.common.pipeline.PreparedPipeline;
import me.bestnuts.shaderlink.common.shader.MojangShaderImportReader;
import me.bestnuts.shaderlink.common.shader.ShaderSource;
import me.bestnuts.shaderlink.common.shader.ShaderSourceLoader;
import me.bestnuts.shaderlink.common.shader.ShaderStage;
import me.bestnuts.shaderlink.common.shader.binding.GlslBindingAnalyzer;
import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExamplePipelineTest {

    @Test
    void preparesDevelopmentPipelineWithEveryDefaultBinding() throws IOException {
        ShaderPipelineDefinition definition = pipeline("smoke");
        PreparedPipeline prepared = new PipelinePreparer(new ShaderSourceLoader(
                new MojangShaderImportReader(this::readShader)
        )).prepare(List.of(definition)).getFirst();

        assertEquals(
                List.of("Sampler0"),
                prepared.passes().getFirst().program().bindings().samplerNames()
        );
        assertEquals(
                List.of("Globals", "ShaderLinkWorld", "ShaderLinkPlayer", "ShaderLinkCamera"),
                prepared.passes().getFirst().program().bindings().uniformBlockNames()
        );
    }

    @Test
    void preparesTerrainStagePipeline() throws IOException {
        ShaderPipelineDefinition definition = pipeline("terrain");
        PreparedPipeline prepared = new PipelinePreparer(new ShaderSourceLoader(
                new MojangShaderImportReader(this::readShader)
        )).prepare(List.of(definition)).getFirst();

        assertEquals(RenderPassType.TERRAIN, prepared.passes().getFirst().definition().type());
        assertEquals(
                List.of("DepthSampler", "Sampler0"),
                prepared.passes().getFirst().program().bindings().samplerNames()
        );
        assertEquals(
                List.of("Projection"),
                prepared.passes().getFirst().program().bindings().uniformBlockNames()
        );
    }

    @Test
    void preparesSkyStagePipeline() throws IOException {
        ShaderPipelineDefinition definition = pipeline("sky");
        PreparedPipeline prepared = new PipelinePreparer(new ShaderSourceLoader(
                new MojangShaderImportReader(this::readShader)
        )).prepare(List.of(definition)).getFirst();

        assertEquals(RenderPassType.SKY, prepared.passes().getFirst().definition().type());
        assertEquals(
                WorldRenderStage.AFTER_SKY,
                prepared.passes().getFirst().definition().worldStage().orElseThrow()
        );
    }

    @Test
    void resolvesAtlasUtilitiesWithoutCreatingExtraSamplerBindings() throws IOException {
        ShaderResource resource = ShaderResource.parse(
                "shaderlink_example:shaderlink/shaders/examples/block_marker.fsh"
        );
        String source = new MojangShaderImportReader(this::readShader).read(resource);
        ShaderSource shader = new ShaderSource(resource, ShaderStage.FRAGMENT, source);

        assertTrue(source.contains("shaderlink_atlas_texel"));
        assertTrue(source.contains("shaderlink_atlas_marker"));
        assertFalse(source.contains("#moj_import"));
        assertEquals(
                List.of("Sampler0"),
                new GlslBindingAnalyzer().analyze(shader).samplerNames()
        );
    }

    @Test
    void preparesEntityGeometryPipelineWithCoreTextureContract() throws IOException {
        ShaderPipelineDefinition definition = pipeline("entity");
        PreparedPipeline prepared = new PipelinePreparer(new ShaderSourceLoader(
                new MojangShaderImportReader(this::readShader)
        )).prepare(List.of(definition)).getFirst();

        assertEquals(RenderPassType.ENTITY, prepared.passes().getFirst().definition().type());
        assertEquals(
                List.of("Sampler2", "Sampler0"),
                prepared.passes().getFirst().program().bindings().samplerNames()
        );
        assertEquals(
                List.of(
                        "Lighting",
                        "DynamicTransforms",
                        "Projection",
                        "ShaderLinkWorld",
                        "ShaderLinkPlayer",
                        "ShaderLinkCamera"
                ),
                prepared.passes().getFirst().program().bindings().uniformBlockNames()
        );
    }

    @Test
    void preparesBlockGeometryPipelineWithAtlasAndChunkContract() throws IOException {
        ShaderPipelineDefinition definition = pipeline("block");
        PreparedPipeline prepared = new PipelinePreparer(new ShaderSourceLoader(
                new MojangShaderImportReader(this::readShader)
        )).prepare(List.of(definition)).getFirst();

        assertEquals(RenderPassType.BLOCK, prepared.passes().getFirst().definition().type());
        assertEquals(
                List.of("Sampler2", "Sampler0"),
                prepared.passes().getFirst().program().bindings().samplerNames()
        );
        assertEquals(
                List.of(
                        "Globals",
                        "Projection",
                        "TerrainUniform",
                        "ChunkSection",
                        "ShaderLinkWorld",
                        "ShaderLinkPlayer",
                        "ShaderLinkCamera"
                ),
                prepared.passes().getFirst().program().bindings().uniformBlockNames()
        );
    }

    @Test
    void preparesWorldItemGeometryPipeline() throws IOException {
        ShaderPipelineDefinition definition = pipeline("item");
        PreparedPipeline prepared = new PipelinePreparer(new ShaderSourceLoader(
                new MojangShaderImportReader(this::readShader)
        )).prepare(List.of(definition)).getFirst();

        assertEquals(RenderPassType.ITEM, prepared.passes().getFirst().definition().type());
        assertEquals(
                List.of("Sampler0"),
                prepared.passes().getFirst().program().bindings().samplerNames()
        );
        assertEquals(
                List.of(
                        "DynamicTransforms",
                        "Projection",
                        "ShaderLinkWorld",
                        "ShaderLinkPlayer",
                        "ShaderLinkCamera"
                ),
                prepared.passes().getFirst().program().bindings().uniformBlockNames()
        );
    }

    @Test
    void preparesParticleGeometryPipelineWithCoreTextureContract() throws IOException {
        ShaderPipelineDefinition definition = pipeline("particle");
        PreparedPipeline prepared = new PipelinePreparer(new ShaderSourceLoader(
                new MojangShaderImportReader(this::readShader)
        )).prepare(List.of(definition)).getFirst();

        assertEquals(RenderPassType.PARTICLE, prepared.passes().getFirst().definition().type());
        assertEquals(
                List.of("Sampler2", "Sampler0"),
                prepared.passes().getFirst().program().bindings().samplerNames()
        );
        assertEquals(
                List.of("Fog", "DynamicTransforms", "Projection", "ShaderLinkWorld"),
                prepared.passes().getFirst().program().bindings().uniformBlockNames()
        );
    }

    @Test
    void preparesGuiPipelineWithCoreColorContract() throws IOException {
        PreparedPipeline prepared = prepare("gui");

        assertEquals(RenderPassType.GUI, prepared.passes().getFirst().definition().type());
        assertEquals(List.of(), prepared.passes().getFirst().program().bindings().samplerNames());
        assertEquals(
                List.of("DynamicTransforms", "Projection"),
                prepared.passes().getFirst().program().bindings().uniformBlockNames()
        );
    }

    @Test
    void preparesTexturedGuiPipelineWithCoreTextureContract() throws IOException {
        PreparedPipeline prepared = prepare("gui_textured");

        assertEquals(RenderPassType.GUI_TEXTURED, prepared.passes().getFirst().definition().type());
        assertEquals(
                List.of("Sampler0"),
                prepared.passes().getFirst().program().bindings().samplerNames()
        );
        assertEquals(
                List.of("DynamicTransforms", "Projection"),
                prepared.passes().getFirst().program().bindings().uniformBlockNames()
        );
    }

    @Test
    void preparesTextPipelineWithGuiAndWorldContracts() throws IOException {
        PreparedPipeline prepared = prepare("text");

        assertEquals(RenderPassType.TEXT, prepared.passes().getFirst().definition().type());
        assertEquals(
                List.of("Sampler2", "Sampler0"),
                prepared.passes().getFirst().program().bindings().samplerNames()
        );
        assertEquals(
                List.of("Fog", "DynamicTransforms", "Projection"),
                prepared.passes().getFirst().program().bindings().uniformBlockNames()
        );
    }

    private PreparedPipeline prepare(String name) throws IOException {
        return new PipelinePreparer(new ShaderSourceLoader(
                new MojangShaderImportReader(this::readShader)
        )).prepare(List.of(pipeline(name))).getFirst();
    }

    private ShaderPipelineDefinition pipeline(String name) throws IOException {
        try (InputStream input = resource(
                "assets/shaderlink_example/shaderlink/pipelines/" + name + ".json"
        )) {
            return new PipelineLoader().load(
                    "shaderlink_example:" + name,
                    new InputStreamReader(input, StandardCharsets.UTF_8)
            );
        }
    }

    private String readShader(ShaderResource resource) throws IOException {
        try (InputStream input = resource("assets/" + resource.namespace() + "/" + resource.path())) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private InputStream resource(String path) throws FileNotFoundException {
        InputStream input = getClass().getClassLoader().getResourceAsStream(path);
        if (input == null) {
            throw new FileNotFoundException(path);
        }
        return input;
    }
}
