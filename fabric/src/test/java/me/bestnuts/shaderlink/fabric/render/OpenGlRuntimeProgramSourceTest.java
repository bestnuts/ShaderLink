package me.bestnuts.shaderlink.fabric.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

class OpenGlRuntimeProgramSourceTest {

    @Test
    void leavesOpenGlSpellingUntouched() {
        String source = "#version 330\nvoid main() { int v = gl_VertexID; }\n";

        assertSame(source, OpenGlRuntimeProgram.openGlSource(source));
    }

    @Test
    void renamesVulkanIndexBuiltInsInPlace() {
        String adapted = OpenGlRuntimeProgram.openGlSource(
                "#version 330\nvoid main() { int v = gl_VertexIndex + gl_InstanceIndex; }\n"
        );

        assertEquals("#version 330\nvoid main() { int v = gl_VertexID + gl_InstanceID; }\n", adapted);
        assertFalse(adapted.contains("#define"));
    }

    @Test
    void renamesOnlyWholeIdentifiers() {
        String adapted = OpenGlRuntimeProgram.openGlSource(
                "#version 330\nint my_gl_VertexIndexCount = gl_VertexIndex % 4;\n"
        );

        assertEquals("#version 330\nint my_gl_VertexIndexCount = gl_VertexID % 4;\n", adapted);
    }
}
