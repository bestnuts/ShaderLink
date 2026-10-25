package me.bestnuts.shaderlink.common.shader.preprocess;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlslPreprocessorEvaluatorTest {

    private final GlslPreprocessorEvaluator evaluator = new GlslPreprocessorEvaluator();

    @Test
    void removesIfdefBranchOnlyWhenMacroIsUndefined() {
        String source = """
                #ifdef GLINT
                uniform sampler2D GlintSampler;
                #endif
                """;

        assertFalse(active(source, PreprocessorEnvironment.EMPTY).contains("GlintSampler"));
        assertTrue(active(source, environment().define("GLINT").build()).contains("GlintSampler"));
    }

    @Test
    void invertsIfndef() {
        String source = """
                #ifndef OIT_ALPHA_ONLY
                uniform sampler2D Sampler2;
                #endif
                """;

        assertTrue(active(source, PreprocessorEnvironment.EMPTY).contains("Sampler2"));
        assertFalse(active(source, environment().define("OIT_ALPHA_ONLY").build()).contains("Sampler2"));
    }

    @Test
    void keepsOnlyTheTakenBranchOfAnElifChain() {
        String source = """
                #if LEVEL == 1
                first
                #elif LEVEL == 2
                second
                #else
                third
                #endif
                """;

        String result = active(source, environment().define("LEVEL", "2").build());

        assertFalse(result.contains("first"));
        assertTrue(result.contains("second"));
        assertFalse(result.contains("third"));
        assertTrue(active(source, PreprocessorEnvironment.EMPTY).contains("third"));
    }

    @Test
    void keepsEveryBranchThatAnUnknownMacroCouldSelect() {
        String source = """
                #ifdef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
                first
                #else
                second
                #endif
                """;

        String result = active(source, environment().unknown("RENDERPEARL_DEPTH_IS_ZERO_TO_ONE").build());

        assertTrue(result.contains("first"));
        assertTrue(result.contains("second"));
    }

    @Test
    void removesBranchesAfterACertainlyTakenBranchEvenWhenAnEarlierOneIsUnknown() {
        String source = """
                #ifdef UNKNOWN_MACRO
                first
                #elif 1
                second
                #else
                third
                #endif
                """;

        String result = active(source, environment().unknown("UNKNOWN_MACRO").build());

        assertTrue(result.contains("first"));
        assertTrue(result.contains("second"));
        assertFalse(result.contains("third"));
    }

    @Test
    void removesNestedBranchesOfAnInactiveParent() {
        String source = """
                #ifdef OIT
                #ifndef MISSING
                nested
                #endif
                #endif
                """;

        assertFalse(active(source, PreprocessorEnvironment.EMPTY).contains("nested"));
    }

    @Test
    void appliesSourceDefinesAndUndefinesInOrder() {
        String source = """
                #define ITEM
                #ifdef ITEM
                defined
                #endif
                #undef ITEM
                #ifdef ITEM
                undefined
                #endif
                """;

        String result = active(source, PreprocessorEnvironment.EMPTY);

        assertTrue(result.contains("defined"));
        assertFalse(result.contains("undefined"));
    }

    @Test
    void ignoresDefinesInsideAnInactiveBranch() {
        String source = """
                #ifdef MISSING
                #define ITEM
                #endif
                #ifdef ITEM
                item
                #endif
                """;

        assertFalse(active(source, PreprocessorEnvironment.EMPTY).contains("item"));
    }

    @Test
    void treatsADefineInsideAnUnknownBranchAsUnknown() {
        String source = """
                #ifdef UNKNOWN_MACRO
                #define ITEM
                #endif
                #ifdef ITEM
                first
                #else
                second
                #endif
                """;

        String result = active(source, environment().unknown("UNKNOWN_MACRO").build());

        assertTrue(result.contains("first"));
        assertTrue(result.contains("second"));
    }

    @Test
    void shortCircuitsLogicalOperatorsAroundUnknownOperands() {
        PreprocessorEnvironment environment = environment().unknown("UNKNOWN_MACRO").build();

        assertFalse(active("#if defined(UNKNOWN_MACRO) && 0\nbody\n#endif\n", environment).contains("body"));
        assertTrue(active("#if defined(UNKNOWN_MACRO) || 1\nbody\n#else\nother\n#endif\n", environment).contains("body"));
        assertFalse(active("#if defined(UNKNOWN_MACRO) || 1\nbody\n#else\nother\n#endif\n", environment).contains("other"));
        assertTrue(active("#if defined(UNKNOWN_MACRO) && 1\nbody\n#endif\n", environment).contains("body"));
    }

    @Test
    void evaluatesDefinedWithAndWithoutParentheses() {
        PreprocessorEnvironment environment = environment().define("OIT").define("OIT_ACCUMULATE").build();

        assertTrue(active("#if defined OIT && defined(OIT_ACCUMULATE)\nbody\n#endif\n", environment).contains("body"));
        assertFalse(active("#if defined(OIT) && !defined(OIT_ACCUMULATE)\nbody\n#endif\n", environment).contains("body"));
    }

    @Test
    void expandsObjectLikeMacrosToIntegerValues() {
        String source = """
                #define BASE 0x10
                #define LEVEL (BASE + 2) * 2
                #if LEVEL == 36 && (LEVEL >> 2) == 9 && 017 == 15 && 3u % 2 == 1
                body
                #endif
                """;

        assertTrue(active(source, PreprocessorEnvironment.EMPTY).contains("body"));
    }

    @Test
    void evaluatesUndefinedIdentifiersAsZero() {
        String source = """
                #if MISSING
                first
                #else
                second
                #endif
                """;

        String result = active(source, PreprocessorEnvironment.EMPTY);

        assertFalse(result.contains("first"));
        assertTrue(result.contains("second"));
    }

    @Test
    void treatsUnlistedCompilerMacrosAsUnknown() {
        String source = """
                #ifdef GL_ARB_shader_draw_parameters
                first
                #endif
                #if __VERSION__ >= 450
                second
                #endif
                """;

        String result = active(source, PreprocessorEnvironment.EMPTY);

        assertTrue(result.contains("first"));
        assertTrue(result.contains("second"));
    }

    @Test
    void treatsUnsupportedConditionsAsUnknown() {
        String source = """
                #define SCALE(x) (x * 2)
                #define LIMIT 0.5
                #if SCALE(1) == 2
                function
                #endif
                #if LIMIT > 0
                floating
                #endif
                #if 1 / 0
                division
                #endif
                #if (1
                malformed
                #endif
                """;

        String result = active(source, PreprocessorEnvironment.EMPTY);

        assertTrue(result.contains("function"));
        assertTrue(result.contains("floating"));
        assertTrue(result.contains("division"));
        assertTrue(result.contains("malformed"));
    }

    @Test
    void reportsFunctionLikeMacrosAsDefined() {
        String source = """
                #define SCALE(x) (x * 2)
                #ifdef SCALE
                body
                #endif
                """;

        assertTrue(active(source, PreprocessorEnvironment.EMPTY).contains("body"));
    }

    @Test
    void stopsOnRecursiveMacros() {
        String source = """
                #define A B
                #define B A
                #if A
                body
                #endif
                """;

        assertTrue(active(source, PreprocessorEnvironment.EMPTY).contains("body"));
    }

    @Test
    void keepsOnlyTheFirstExpansionBehindAGeneratedIncludeGuard() {
        String source = """
                #ifndef SHADERLINK_INCLUDE_1
                #define SHADERLINK_INCLUDE_1
                uniform Projection
                #endif
                #ifndef SHADERLINK_INCLUDE_1
                #define SHADERLINK_INCLUDE_1
                uniform Projection
                #endif
                """;

        String result = active(source, PreprocessorEnvironment.EMPTY);

        assertEquals(1, result.split("uniform Projection", -1).length - 1);
    }

    @Test
    void ignoresDirectivesInsideComments() {
        String source = """
                // #ifdef MISSING
                /*
                #ifdef MISSING
                */
                visible
                #ifdef GLINT // only with glint
                shine
                #endif /* GLINT */
                after
                """;

        String result = active(source, PreprocessorEnvironment.EMPTY);

        assertTrue(result.contains("visible"));
        assertFalse(result.contains("shine"));
        assertTrue(result.contains("after"));
    }

    @Test
    void joinsContinuedDirectiveLines() {
        String source = "#if defined(OIT) && \\\n    defined(MISSING)\nbody\n#endif\n";

        assertFalse(active(source, environment().define("OIT").build()).contains("body"));
    }

    @Test
    void preservesLineCountAndCarriageReturns() {
        String source = "#ifdef MISSING\r\nremoved\r\n#endif\r\nkept\r\n";

        String result = active(source, PreprocessorEnvironment.EMPTY);

        assertEquals(source.split("\n", -1).length, result.split("\n", -1).length);
        assertTrue(result.contains("kept\r\n"));
        assertFalse(result.contains("removed"));
    }

    @Test
    void ignoresUnbalancedEndif() {
        String source = "#endif\nbody\n";

        assertTrue(active(source, PreprocessorEnvironment.EMPTY).contains("body"));
    }

    @Test
    void removesVanillaGlintAndOitBindingsWhenTheirMacrosAreUndefined() {
        String source = """
                #ifdef OIT
                    #if defined(OIT_TRANSMITTANCE) || defined(OIT_ACCUMULATE)
                uniform sampler2D DepthBoundsSampler;
                    #endif
                    #if defined(OIT_DEPTH_BOUNDS)
                    #elif defined(OIT_TRANSMITTANCE)
                    #else
                uniform sampler2D Coeff0;
                    #endif
                #endif
                uniform sampler2D Sampler0;
                #ifdef GLINT
                uniform sampler2D GlintSampler;
                #endif
                """;

        String plain = active(source, PreprocessorEnvironment.EMPTY);
        String accumulate = active(source, environment().define("OIT").define("OIT_ACCUMULATE").build());

        assertTrue(plain.contains("Sampler0"));
        assertFalse(plain.contains("DepthBoundsSampler"));
        assertFalse(plain.contains("Coeff0"));
        assertFalse(plain.contains("GlintSampler"));
        assertTrue(accumulate.contains("DepthBoundsSampler"));
        assertTrue(accumulate.contains("Coeff0"));
    }

    @Test
    void rejectsInvalidEnvironmentMacros() {
        assertThrows(IllegalArgumentException.class, () -> environment().define("1INVALID"));
        assertThrows(IllegalArgumentException.class, () -> environment().define("NAME", "1\n2"));
        assertEquals(
                environment().define("A", "1").unknown("B").build(),
                environment().unknown("B").define("A", " 1 ").build()
        );
    }

    private String active(String source, PreprocessorEnvironment environment) {
        return evaluator.activeSource(source, environment);
    }

    private static PreprocessorEnvironment.Builder environment() {
        return PreprocessorEnvironment.builder();
    }
}
