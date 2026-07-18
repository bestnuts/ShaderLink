package me.bestnuts.shaderlink.common.shader.binding;

import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.common.shader.ShaderSource;
import me.bestnuts.shaderlink.common.shader.ShaderStage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GlslBindingAnalyzerTest {

    private final GlslBindingAnalyzer analyzer = new GlslBindingAnalyzer();

    @Test
    void extractsSamplerAndStd140BlockDeclarations() {
        ShaderBindings bindings = analyze("""
                #version 150
                // uniform sampler2D IgnoredLine;
                /* layout(std140) uniform IgnoredBlock { vec4 Value; }; */
                layout(binding = 0, std140) uniform Globals {
                    vec2 ScreenSize;
                    float GameTime;
                } globals;
                uniform sampler2D Sampler0, Sampler1;
                uniform usampler2D IntegerSampler;
                void main() {}
                """);

        assertEquals(List.of("Sampler0", "Sampler1", "IntegerSampler"), bindings.samplerNames());
        assertEquals(List.of("Globals"), bindings.uniformBlockNames());
        assertEquals("sampler2D", bindings.samplers().getFirst().type());
    }

    @Test
    void rejectsUnsupportedOrIncompleteDeclarations() {
        assertThrows(ShaderBindingException.class, () -> analyze("""
                uniform Block { float Value; };
                """));
        assertThrows(ShaderBindingException.class, () -> analyze("""
                uniform sampler2D Textures[2];
                """));
        assertThrows(ShaderBindingException.class, () -> analyze("""
                /* unfinished
                """));
    }

    @Test
    void mergesMatchingStageBindingsAndRejectsConflicts() {
        ShaderBindings vertex = analyze("""
                layout(std140) uniform Globals { vec2 ScreenSize; };
                uniform sampler2D Sampler0;
                """);
        ShaderBindings matchingFragment = analyze("""
                layout(std140) uniform Globals { vec2 ScreenSize; };
                uniform sampler2D Sampler0;
                """);
        ShaderBindings samplerConflict = analyze("uniform samplerCube Sampler0;");
        ShaderBindings blockConflict = analyze("""
                layout(std140) uniform Globals { vec4 ScreenSize; };
                """);

        ShaderBindings merged = vertex.merge(matchingFragment);

        assertEquals(List.of("Sampler0"), merged.samplerNames());
        assertEquals(List.of("Globals"), merged.uniformBlockNames());
        assertThrows(ShaderBindingException.class, () -> vertex.merge(samplerConflict));
        assertThrows(ShaderBindingException.class, () -> vertex.merge(blockConflict));
    }

    private ShaderBindings analyze(String content) {
        return analyzer.analyze(new ShaderSource(
                ShaderResource.parse("example:shaders/core/test.glsl"),
                ShaderStage.FRAGMENT,
                content
        ));
    }
}
