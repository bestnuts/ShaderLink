package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.BlockRenderLayer;
import me.bestnuts.shaderlink.api.pipeline.ColorWriteMask;
import me.bestnuts.shaderlink.api.pipeline.DepthTest;
import me.bestnuts.shaderlink.api.pipeline.RenderPass;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.ShaderPipelineDefinition;
import me.bestnuts.shaderlink.api.pipeline.WorldRenderStage;
import me.bestnuts.shaderlink.api.pipeline.ItemTextureMarker;
import me.bestnuts.shaderlink.api.pipeline.ItemPositionYAbove;
import me.bestnuts.shaderlink.api.pipeline.ItemPositionYBelow;
import me.bestnuts.shaderlink.api.pipeline.ItemRenderMode;
import me.bestnuts.shaderlink.api.pipeline.ItemSelectorGroup;
import me.bestnuts.shaderlink.api.pipeline.ItemVertexColor;
import me.bestnuts.shaderlink.api.pipeline.ColorRange;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PipelineLoaderTest {

    private final PipelineLoader loader = new PipelineLoader();

    @Test
    void loadsNestedSelectorGroups() {
        ShaderPipelineDefinition pipeline = load(pass("item", "example:item.vsh", """
                ,"selectors":{"any":[
                  {"all":[{"type":"texture_marker","rgb":[0,0,0],"alpha":[17,20]},
                    {"type":"vertex_color","red":[189,255],"blue":[0]}]},
                  {"type":"position_y_below","value":-1000}
                ]}
                """));
        ItemSelectorGroup group = (ItemSelectorGroup) pipeline.passes().getFirst().itemSelectors().getFirst();
        assertFalse(group.all());
        ItemSelectorGroup all = (ItemSelectorGroup) group.selectors().getFirst();
        assertTrue(all.all());
        assertEquals(new ItemVertexColor(new ColorRange(189, 255), new ColorRange(0, 255), new ColorRange(0, 0)), all.selectors().get(1));
        assertTrue(group.matches(selector -> selector instanceof ItemPositionYBelow));
        assertFalse(all.matches(selector -> selector instanceof ItemVertexColor));
        assertTrue(all.matches(selector -> true));
        assertFalse(group.matches(selector -> false));
    }

    @Test
    void vertexColorUsesInclusiveChannelsAndIgnoresAlpha() {
        ItemVertexColor color = new ItemVertexColor(new ColorRange(189, 255), new ColorRange(0, 255), new ColorRange(0, 0));
        assertTrue(color.matches(0xFFBD0000));
        assertTrue(color.matches(0x00FFFF00));
        assertFalse(color.matches(0xFFBCFF00));
        assertFalse(color.matches(0xFFFF0001));
    }

    @Test
    void rejectsInvalidColorRanges() {
        for (String range : List.of("[]", "[0,1,2]", "[-1]", "[256]", "[200,100]", "[1.5]")) {
            assertFailure(pass("item", "example:item.vsh", ",\"selectors\":{\"type\":\"vertex_color\",\"red\":" + range + "}"), "selectors.red", "");
        }
        assertFailure(pass("item", "example:item.vsh", ",\"selectors\":{\"type\":\"vertex_color\"}"), "selectors", "at least one");
    }

    @Test
    void rejectsEmptyOrAmbiguousGroups() {
        assertFailure(pass("item", "example:item.vsh", ",\"selectors\":{\"all\":[]}"), "selectors.all", "");
        assertFailure(pass("item", "example:item.vsh", ",\"selectors\":{\"all\":[],\"any\":[]}"), "selectors.any", "");
        String selector = "{\"type\":\"vertex_color\",\"blue\":[0]}";
        for (int index = 0; index < 18; index++) selector = "{\"all\":[" + selector + "]}";
        assertFailure(pass("item", "example:item.vsh", ",\"selectors\":" + selector), "selectors", "nesting exceeds");
    }

    @Test
    void loadsCompletePipeline() {
        ShaderPipelineDefinition pipeline = load("""
                {
                  "passes": [
                    {
                      "name": "color_grade",
                      "type": "fullscreen",
                      "vertex": "example:shaders/core/fullscreen.vsh",
                      "fragment": "example:shaders/core/color_grade.fsh",
                      "blend": "alpha",
                      "priority": 20
                    }
                  ]
                }
                """);

        RenderPass pass = pipeline.passes().getFirst();

        assertEquals("example:color_grade", pipeline.id());
        assertEquals("color_grade", pass.name());
        assertEquals(RenderPassType.FULLSCREEN, pass.type());
        assertEquals("example:shaders/core/fullscreen.vsh", pass.program().vertexShader().toString());
        assertEquals("example:shaders/core/color_grade.fsh", pass.program().fragmentShader().toString());
        assertEquals(BlendMode.ALPHA, pass.blendMode());
        assertEquals(20, pass.priority());
    }

    @Test
    void appliesOptionalDefaults() {
        ShaderPipelineDefinition pipeline = load("""
                {
                  "passes": [
                    {
                      "name": "main",
                      "type": "fullscreen",
                      "vertex": "example:shaders/core/fullscreen.vsh",
                      "fragment": "example:shaders/core/main.fsh"
                    }
                  ]
                }
                """);

        RenderPass pass = pipeline.passes().getFirst();

        assertEquals(BlendMode.OPAQUE, pass.blendMode());
        assertEquals(0, pass.priority());
        assertEquals(DepthTest.ALWAYS, pass.renderState().depthTest());
        assertEquals(ColorWriteMask.RGBA, pass.renderState().colorWrite());
    }

    @Test
    void appliesReversedDepthDefaultToGeometry() {
        ShaderPipelineDefinition pipeline = load(pass("item", "example:main.vsh", ""));

        RenderPass pass = pipeline.passes().getFirst();

        assertEquals(DepthTest.GREATER_EQUAL, pass.renderState().depthTest());
        assertFalse(pass.renderState().depthWrite());
    }

    @Test
    void loadsRenderStateAndBlockLayers() {
        ShaderPipelineDefinition pipeline = load(pass(
                "block",
                "example:main.vsh",
                """
                ,"state": {
                  "depth_test": "equal",
                  "depth_write": true,
                  "cull": true,
                  "color_write": "rgb",
                  "block_layers": ["solid", "cutout"]
                }
                """
        ));

        RenderPass pass = pipeline.passes().getFirst();

        assertEquals(DepthTest.EQUAL, pass.renderState().depthTest());
        assertTrue(pass.renderState().depthWrite());
        assertTrue(pass.renderState().cull());
        assertEquals(ColorWriteMask.RGB, pass.renderState().colorWrite());
        assertEquals(Set.of(BlockRenderLayer.SOLID, BlockRenderLayer.CUTOUT), pass.renderState().blockLayers());
    }

    @Test
    void rejectsInvalidRenderState() {
        assertFailure(
                pass("fullscreen", "example:main.vsh", ",\"state\":{\"depth_write\":true}"),
                "$.passes[0]",
                "depth state is only configurable"
        );
        assertFailure(
                pass("entity", "example:main.vsh", ",\"state\":{\"block_layers\":[\"solid\"]}"),
                "$.passes[0]",
                "blockLayers are only supported"
        );
        assertFailure(
                pass("block", "example:main.vsh", ",\"state\":{\"block_layers\":[]}"),
                "$.passes[0].state.block_layers",
                "must not be empty"
        );
        assertFailure(
                pass("block", "example:main.vsh", ",\"state\":{\"block_layers\":[\"solid\",\"solid\"]}"),
                "$.passes[0].state.block_layers[1]",
                "duplicate value"
        );
    }

    @Test
    void reportsUnknownAndMissingFieldsAtTheirPaths() {
        assertFailure("{\"passess\": []}", "$.passess", "unknown field");
        assertFailure("{\"passes\": [{}]}", "$.passes[0].name", "required field is missing");
        assertFailure("""
                {"passes": [{
                  "name": "main",
                  "type": "fullscreen",
                  "vertex": "example:main.vsh",
                  "fragment": "example:main.fsh",
                  "blned": "alpha"
                }]}
                """, "$.passes[0].blned", "unknown field");
    }

    @Test
    void rejectsWrongJsonTypesAndUnsupportedValues() {
        assertFailure("[]", "$", "expected object");
        assertFailure("{\"passes\": {}}", "$.passes", "expected array");
        assertFailure(pass("fullscreen", "example:main.vsh", ",\"priority\":1.5"), "$.passes[0].priority", "expected integer");
        assertFailure(pass("compute", "example:main.vsh", ""), "$.passes[0].type", "unsupported value");
        assertFailure(pass("fullscreen", "main.vsh", ""), "$.passes[0].vertex", "must be namespaced");
    }

    @Test
    void loadsDeclaredRenderElementTypes() {
        ShaderPipelineDefinition pipeline = load(pass("entity", "example:main.vsh", ""));

        assertEquals(RenderPassType.ENTITY, pipeline.passes().getFirst().type());
    }

    @Test
    void loadsPositionYAboveSelector() {
        ShaderPipelineDefinition pipeline = load(pass(
                "item",
                "example:main.vsh",
                ",\"mode\":\"replace\",\"selectors\":[{\"type\":\"position_y_above\",\"value\":512}]"
        ));

        assertEquals(List.of(new ItemPositionYAbove(512.0F)), pipeline.passes().getFirst().itemSelectors());
        assertFailure(
                pass("item", "example:main.vsh", ",\"selectors\":[{\"type\":\"position_y_above\"}]"),
                "$.passes[0].selectors[0].value",
                "required field is missing"
        );
    }

    @Test
    void loadsItemSelectorsAndRenderMode() {
        ShaderPipelineDefinition pipeline = load(pass(
                "item",
                "example:main.vsh",
                ",\"mode\":\"replace\",\"selectors\":["
                        + "{\"type\":\"texture_marker\",\"rgb\":[0,0,0],\"alpha\":[17,20]},"
                        + "{\"type\":\"position_y_below\",\"value\":-1000.0}]"
        ));

        assertEquals(
                List.of(
                        new ItemTextureMarker(0, 0, 0, 17, 20),
                        new ItemPositionYBelow(-1000.0F)
                ),
                pipeline.passes().getFirst().itemSelectors()
        );
        assertEquals(ItemRenderMode.REPLACE, pipeline.passes().getFirst().itemRenderMode());
        assertFailure(
                pass("map", "example:main.vsh", ",\"selectors\":[{\"type\":\"position_y_below\",\"value\":-1000.0}]"),
                "$.passes[0]",
                "only supported for ITEM, ENTITY and PARTICLE"
        );
    }

    @Test
    void loadsEntityPositionSelectorsAndRejectsTextureMarkers() {
        ShaderPipelineDefinition pipeline = load(pass(
                "entity",
                "example:main.vsh",
                ",\"mode\":\"replace\",\"selectors\":{\"any\":["
                        + "{\"type\":\"position_y_below\",\"value\":-512},"
                        + "{\"type\":\"position_y_above\",\"value\":512}]}"
        ));

        assertEquals(
                List.of(new ItemSelectorGroup(false, List.of(
                        new ItemPositionYBelow(-512.0F),
                        new ItemPositionYAbove(512.0F)
                ))),
                pipeline.passes().getFirst().itemSelectors()
        );
        assertEquals(ItemRenderMode.REPLACE, pipeline.passes().getFirst().itemRenderMode());
        assertFailure(
                pass("entity", "example:main.vsh", ",\"selectors\":{\"any\":[{\"type\":\"texture_marker\",\"rgb\":[0,0,0],\"alpha\":[17,20]}]}"),
                "$.passes[0]",
                "ENTITY selectors do not support texture_marker"
        );
    }

    @Test
    void loadsParticleVertexColorSelectorsAndRejectsItemOnlySelectors() {
        ShaderPipelineDefinition pipeline = load(pass(
                "particle",
                "example:main.vsh",
                ",\"mode\":\"replace\",\"selectors\":{\"any\":[{\"type\":\"vertex_color\",\"red\":[254]}]}"
        ));

        assertEquals(
                List.of(new ItemSelectorGroup(false, List.of(new ItemVertexColor(
                        new ColorRange(254, 254),
                        new ColorRange(0, 255),
                        new ColorRange(0, 255)
                )))),
                pipeline.passes().getFirst().itemSelectors()
        );
        assertEquals(ItemRenderMode.REPLACE, pipeline.passes().getFirst().itemRenderMode());
        assertFailure(
                pass("particle", "example:main.vsh", ",\"selectors\":[{\"type\":\"position_y_below\",\"value\":-1000.0}]"),
                "$.passes[0]",
                "PARTICLE selectors only support vertex_color"
        );
    }

    @Test
    void loadsDefaultAndExplicitTerrainStages() {
        ShaderPipelineDefinition defaultStage = load(pass("terrain", "example:main.vsh", ""));
        ShaderPipelineDefinition explicitStage = load(pass(
                "terrain",
                "example:main.vsh",
                ",\"stage\":\"after_translucent_terrain\""
        ));

        assertEquals(
                WorldRenderStage.AFTER_OPAQUE_TERRAIN,
                defaultStage.passes().getFirst().worldStage().orElseThrow()
        );
        assertEquals(
                WorldRenderStage.AFTER_TRANSLUCENT_TERRAIN,
                explicitStage.passes().getFirst().worldStage().orElseThrow()
        );
    }

    @Test
    void rejectsStageWithoutMatchingRenderType() {
        assertFailure(
                pass("fullscreen", "example:main.vsh", ",\"stage\":\"after_opaque_terrain\""),
                "$.passes[0]",
                "worldStage is not supported"
        );
        assertFailure(
                pass("terrain", "example:main.vsh", ",\"stage\":\"after_sky\""),
                "$.passes[0]",
                "does not support world stage"
        );
    }

    @Test
    void rejectsRemovedBindingFieldsAndDuplicatePassNames() {
        assertFailure(
                pass("fullscreen", "example:main.vsh", ",\"samplers\":[\"Sampler0\"]"),
                "$.passes[0].samplers",
                "unknown field"
        );
        assertFailure("""
                {"passes": [
                  {"name":"same","type":"fullscreen","vertex":"example:a.vsh","fragment":"example:a.fsh"},
                  {"name":"same","type":"fullscreen","vertex":"example:b.vsh","fragment":"example:b.fsh"}
                ]}
                """, "$", "duplicate render pass");
    }

    private ShaderPipelineDefinition load(String json) {
        return loader.load("example:color_grade", new StringReader(json));
    }

    private String pass(String type, String vertex, String additionalFields) {
        return """
                {"passes":[{
                  "name":"main",
                  "type":"%s",
                  "vertex":"%s",
                  "fragment":"example:main.fsh"%s
                }]}
                """.formatted(type, vertex, additionalFields);
    }

    private void assertFailure(String json, String path, String reason) {
        PipelineLoadingException exception = assertThrows(PipelineLoadingException.class, () -> load(json));

        assertTrue(exception.getMessage().contains(path), exception.getMessage());
        assertTrue(exception.getMessage().contains(reason), exception.getMessage());
    }
}
