package me.bestnuts.shaderlink.common.shader;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpirvShaderAdapterTest {

    private static final List<String> ENTITY = List.of("Position", "Color", "UV0", "UV1", "UV2", "Normal");

    @Test
    void placesVertexInputsAtTheirVertexFormatIndex() {
        SpirvShaderAdapter.Adapted adapted = adapt(
                "#version 330\nin vec3 Position;\nin vec2 UV0;\nin vec3 Normal;\nvoid main() {}\n",
                "#version 330\nvoid main() {}\n"
        );

        assertTrue(adapted.vertex().contains("layout(location = 0) in vec3 Position;"));
        assertTrue(adapted.vertex().contains("layout(location = 2) in vec2 UV0;"));
        assertTrue(adapted.vertex().contains("layout(location = 5) in vec3 Normal;"));
    }

    @Test
    void matchesVaryingsByNameAcrossStages() {
        SpirvShaderAdapter.Adapted adapted = adapt(
                "#version 330\nout vec2 texCoord;\nout vec4 vertexColor;\nvoid main() {}\n",
                "#version 330\nin vec4 vertexColor;\nin vec2 texCoord;\nout vec4 fragColor;\nvoid main() {}\n"
        );

        assertTrue(adapted.vertex().contains("layout(location = 0) out vec2 texCoord;"));
        assertTrue(adapted.vertex().contains("layout(location = 1) out vec4 vertexColor;"));
        assertTrue(adapted.fragment().contains("layout(location = 1) in vec4 vertexColor;"));
        assertTrue(adapted.fragment().contains("layout(location = 0) in vec2 texCoord;"));
        assertTrue(adapted.fragment().contains("layout(location = 0) out vec4 fragColor;"));
    }

    @Test
    void keepsExplicitLocationsAndAllocatesAroundThem() {
        SpirvShaderAdapter.Adapted adapted = adapt(
                "#version 330\nlayout(location = 0) out vec2 texCoord;\nout vec4 vertexColor;\nvoid main() {}\n",
                "#version 330\nin vec2 texCoord;\nin vec4 vertexColor;\nvoid main() {}\n"
        );

        assertTrue(adapted.vertex().contains("layout(location = 0) out vec2 texCoord;"));
        assertTrue(adapted.vertex().contains("layout(location = 1) out vec4 vertexColor;"));
        assertTrue(adapted.fragment().contains("layout(location = 0) in vec2 texCoord;"));
        assertTrue(adapted.fragment().contains("layout(location = 1) in vec4 vertexColor;"));
    }

    @Test
    void reservesEveryColumnOfAMatrixVarying() {
        SpirvShaderAdapter.Adapted adapted = adapt(
                "#version 330\nout mat4 transform;\nout vec2 texCoord;\nvoid main() {}\n",
                "#version 330\nin mat4 transform;\nin vec2 texCoord;\nvoid main() {}\n"
        );

        assertTrue(adapted.vertex().contains("layout(location = 0) out mat4 transform;"));
        assertTrue(adapted.vertex().contains("layout(location = 4) out vec2 texCoord;"));
    }

    @Test
    void sharesOneLocationAcrossConditionalRedeclarations() {
        SpirvShaderAdapter.Adapted adapted = adapt(
                "#version 330\n#ifdef A\nout vec4 tint;\n#else\nout vec4 tint;\n#endif\nout vec2 uv;\nvoid main() {}\n",
                "#version 330\nin vec4 tint;\nin vec2 uv;\nvoid main() {}\n"
        );

        assertEquals(2, count(adapted.vertex(), "layout(location = 0) out vec4 tint;"));
        assertTrue(adapted.vertex().contains("layout(location = 1) out vec2 uv;"));
    }

    @Test
    void splitsMultipleDeclaratorsWithoutAddingLines() {
        String vertex = "#version 330\nout vec2 a, b;\nvoid main() {}\n";
        SpirvShaderAdapter.Adapted adapted = adapt(vertex, "#version 330\nin vec2 a;\nin vec2 b;\nvoid main() {}\n");

        assertTrue(adapted.vertex().contains(
                "layout(location = 0) out vec2 a; layout(location = 1) out vec2 b;"
        ));
    }

    @Test
    void keepsInterpolationQualifiersAndTrailingComments() {
        SpirvShaderAdapter.Adapted adapted = adapt(
                "#version 330\nflat out int material; // material id\nvoid main() {}\n",
                "#version 330\nflat in int material;\nvoid main() {}\n"
        );

        assertTrue(adapted.vertex().contains("layout(location = 0) flat out int material; // material id"));
        assertTrue(adapted.fragment().contains("layout(location = 0) flat in int material;"));
    }

    @Test
    void ignoresFunctionScopeAndCommentedDeclarations() {
        SpirvShaderAdapter.Adapted adapted = adapt(
                "#version 330\n/*\nout vec2 hidden;\n*/\n// out vec2 comment;\nvoid main() {\n    float x = 1.0;\n}\n",
                "#version 330\nvoid main() {}\n"
        );

        assertFalse(adapted.vertex().contains("layout(location"));
    }

    @Test
    void renamesVertexIndexBuiltIns() {
        SpirvShaderAdapter.Adapted adapted = adapt(
                "#version 330\nvoid main() { int v = gl_VertexID + gl_InstanceID; }\n",
                "#version 330\nvoid main() {}\n"
        );

        assertTrue(adapted.vertex().contains("gl_VertexIndex + gl_InstanceIndex"));
        assertFalse(adapted.vertex().contains("gl_VertexID"));
    }

    @Test
    void renamesSamplerIdentifiersButKeepsTheSamplerType() {
        SpirvShaderAdapter.Adapted adapted = adapt(
                "#version 330\nvoid main() {}\n",
                "#version 330\nuniform sampler2D Sampler0;\nuniform sampler shadow;\n"
                        + "vec4 fetch(sampler2D sampler, vec2 uv) { return texture(sampler, uv); }\nvoid main() {}\n"
        );

        assertTrue(adapted.fragment().contains(
                "vec4 fetch(sampler2D shaderlink_sampler, vec2 uv) { return texture(shaderlink_sampler, uv); }"
        ));
        assertTrue(adapted.fragment().contains("uniform sampler shadow;"));
        assertTrue(adapted.fragment().contains("uniform sampler2D Sampler0;"));
    }

    @Test
    void requiresSeparateShaderObjectsAndKeepsLineNumbers() {
        SpirvShaderAdapter.Adapted adapted = adapt(
                "#version 330\nout vec2 uv;\nvoid main() {}\n",
                "#version 330\nin vec2 uv;\nvoid main() {}\n"
        );

        List<String> lines = adapted.vertex().lines().toList();
        assertEquals("#version 330", lines.get(0));
        assertEquals("#extension GL_ARB_separate_shader_objects : require", lines.get(1));
        assertEquals("#line 2", lines.get(2));
        assertEquals("layout(location = 0) out vec2 uv;", lines.get(3));
    }

    @Test
    void leavesModernVersionsWithoutTheExtension() {
        SpirvShaderAdapter.Adapted adapted = adapt(
                "#version 450\nout vec2 uv;\nvoid main() {}\n",
                "#version 450\nin vec2 uv;\nvoid main() {}\n"
        );

        assertFalse(adapted.vertex().contains("GL_ARB_separate_shader_objects"));
    }

    @Test
    void placesUnknownVertexInputsAfterTheFormat() {
        SpirvShaderAdapter.Adapted adapted = adapt(
                "#version 330\nin vec3 Position;\nin vec4 Custom;\nvoid main() {}\n",
                "#version 330\nvoid main() {}\n"
        );

        assertTrue(adapted.vertex().contains("layout(location = 6) in vec4 Custom;"));
    }

    @Test
    void sizesArraysFromLiteralsAndDefines() {
        assertEquals(3, SpirvShaderAdapter.typeSlots("vec4[3]", Map.of()));
        assertEquals(8, SpirvShaderAdapter.typeSlots("mat4[COUNT]", Map.of("COUNT", 2)));
        assertEquals(2, SpirvShaderAdapter.typeSlots("dvec4", Map.of()));
        assertEquals(3, SpirvShaderAdapter.typeSlots("mat3x2", Map.of()));
    }

    private static SpirvShaderAdapter.Adapted adapt(String vertex, String fragment) {
        return SpirvShaderAdapter.adapt(vertex, fragment, ENTITY);
    }

    private static int count(String source, String value) {
        return source.split(java.util.regex.Pattern.quote(value), -1).length - 1;
    }
}
