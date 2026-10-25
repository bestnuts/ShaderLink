package me.bestnuts.shaderlink.common.shader.binding;

import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.common.shader.ShaderSource;
import me.bestnuts.shaderlink.common.shader.ShaderStage;
import me.bestnuts.shaderlink.common.shader.preprocess.PreprocessorEnvironment;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProgramBindingsTest {

    private static final ShaderSource VERTEX = source("main.vsh", ShaderStage.VERTEX, """
            #version 330
            #ifndef OIT_ALPHA_ONLY
            uniform sampler2D Sampler2;
            #endif
            void main() {}
            """);
    private static final ShaderSource FRAGMENT = source("main.fsh", ShaderStage.FRAGMENT, """
            #version 330
            #ifdef GLINT
            layout(std140) uniform Globals { float GlintAlpha; };
            uniform sampler2D GlintSampler;
            #endif
            uniform sampler2D Sampler0;
            void main() {}
            """);

    private final GlslBindingAnalyzer analyzer = new GlslBindingAnalyzer();

    @Test
    void listsEveryBranchLikeTheAnalyzer() {
        ProgramBindings bindings = ProgramBindings.analyze(analyzer, VERTEX, FRAGMENT);

        assertEquals(analyzer.analyze(VERTEX).merge(analyzer.analyze(FRAGMENT)), bindings.allBranches());
        assertEquals(List.of("Sampler2", "GlintSampler", "Sampler0"), bindings.allBranches().samplerNames());
    }

    @Test
    void listsOnlyActiveBindingsForAnEnvironment() {
        ProgramBindings bindings = ProgramBindings.analyze(analyzer, VERTEX, FRAGMENT);

        ShaderBindings plain = bindings.active(PreprocessorEnvironment.EMPTY);
        ShaderBindings glint = bindings.active(PreprocessorEnvironment.builder().define("GLINT").build());
        ShaderBindings alphaOnly = bindings.active(PreprocessorEnvironment.builder().define("OIT_ALPHA_ONLY").build());

        assertEquals(List.of("Sampler2", "Sampler0"), plain.samplerNames());
        assertEquals(List.of(), plain.uniformBlockNames());
        assertEquals(List.of("Sampler2", "GlintSampler", "Sampler0"), glint.samplerNames());
        assertEquals(List.of("Globals"), glint.uniformBlockNames());
        assertEquals(List.of("Sampler0"), alphaOnly.samplerNames());
    }

    @Test
    void cachesActiveBindingsPerEnvironment() {
        ProgramBindings bindings = ProgramBindings.analyze(analyzer, VERTEX, FRAGMENT);

        assertSame(
                bindings.active(PreprocessorEnvironment.builder().define("GLINT").build()),
                bindings.active(PreprocessorEnvironment.builder().define("GLINT").build())
        );
    }

    @Test
    void reportsErrorsOfActiveDeclarationsWithTheShaderResource() {
        ShaderSource fragment = source("arrays.fsh", ShaderStage.FRAGMENT, """
                #ifdef ARRAYS
                uniform sampler2D Samplers[4];
                #endif
                uniform sampler2D Sampler0;
                """);

        ShaderBindingException exception = assertThrows(
                ShaderBindingException.class,
                () -> ProgramBindings.analyze(analyzer, VERTEX, fragment)
        );

        assertEquals(
                "Invalid shader bindings in shaderlink:shaders/core/arrays.fsh: Sampler arrays are not supported: Samplers",
                exception.getMessage()
        );
    }

    @Test
    void fixedBindingsIgnoreTheEnvironment() {
        ShaderBindings fixed = analyzer.analyze(FRAGMENT);
        ProgramBindings bindings = ProgramBindings.fixed(fixed);

        assertSame(fixed, bindings.allBranches());
        assertSame(fixed, bindings.active(PreprocessorEnvironment.EMPTY));
    }

    private static ShaderSource source(String name, ShaderStage stage, String content) {
        return new ShaderSource(new ShaderResource("shaderlink", "shaders/core/" + name), stage, content);
    }
}
