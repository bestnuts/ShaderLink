package me.bestnuts.shaderlink.fabric.render;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class OpenGlRuntimeProgramSourceTest {

    @Test
    void leavesOpenGlSpellingUntouched() {
        String source = "#version 330\nvoid main() { int v = gl_VertexID; }\n";

        assertSame(source, OpenGlRuntimeProgram.openGlSource(source));
    }

    @Test
    void mapsVulkanIndexBuiltInsAndKeepsLineNumbers() {
        String adapted = OpenGlRuntimeProgram.openGlSource(
                "#version 330\nvoid main() { int v = gl_VertexIndex + gl_InstanceIndex; }\n"
        );

        List<String> lines = adapted.lines().toList();
        assertEquals("#version 330", lines.get(0));
        assertEquals("#define gl_VertexIndex gl_VertexID", lines.get(1));
        assertEquals("#define gl_InstanceIndex gl_InstanceID", lines.get(2));
        assertEquals("#line 2", lines.get(3));
        assertEquals("void main() { int v = gl_VertexIndex + gl_InstanceIndex; }", lines.get(4));
    }
}
