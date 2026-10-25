package me.bestnuts.shaderlink.common.shader;

import me.bestnuts.shaderlink.api.shader.ShaderResource;
import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MojangShaderImportReaderTest {

    private static final ShaderResource ROOT = new ShaderResource("shaderlink", "shaders/core/main.vsh");

    @Test
    void resolvesNamespacedImportsAndHighestGlslVersion() throws Exception {
        ShaderResource fog = new ShaderResource("minecraft", "shaders/include/fog.glsl");
        Map<ShaderResource, String> sources = Map.of(
                ROOT, """
                        #version 330
                        #moj_import <minecraft:fog.glsl>
                        void main() {}
                        """,
                fog, """
                        #version 450
                        float fog_value() { return 1.0; }
                        """
        );

        String source = reader(sources).read(ROOT);

        assertTrue(source.startsWith("#version 450"));
        assertTrue(source.contains("/*#version 450*/"));
        assertTrue(source.contains("float fog_value()"));
        assertTrue(source.contains("#line 0 1"));
        assertFalse(source.contains("#moj_import"));
        assertEquals(1, activeVersionCount(source));
    }

    @Test
    void resolvesRelativeAndNestedImports() throws Exception {
        ShaderResource local = new ShaderResource("shaderlink", "shaders/core/local.glsl");
        ShaderResource shared = new ShaderResource("shaderlink", "shaders/include/shared.glsl");
        Map<ShaderResource, String> sources = Map.of(
                ROOT, "#version 330\n#moj_import \"local.glsl\"\n",
                local, "#version 330\n#moj_import \"../include/shared.glsl\"\n",
                shared, "#version 330\nfloat shared_value = 1.0;\n"
        );

        String source = reader(sources).read(ROOT);

        assertTrue(source.contains("float shared_value = 1.0;"));
        assertTrue(source.contains("#line 0 1"));
        assertTrue(source.contains("#line 0 2"));
    }

    @Test
    void resolvesUnnamespacedAngleImportsToMinecraft() throws Exception {
        ShaderResource fog = new ShaderResource("minecraft", "shaders/include/fog.glsl");
        Map<ShaderResource, String> sources = Map.of(
                ROOT, "#version 330\n#moj_import <fog.glsl>\n",
                fog, "#version 330\nfloat fog_value = 1.0;\n"
        );

        String source = reader(sources).read(ROOT);

        assertTrue(source.contains("float fog_value = 1.0;"));
    }

    @Test
    void expandsIncludeDirectivesLikeMojangImports() throws Exception {
        ShaderResource oit = new ShaderResource("minecraft", "shaders/include/oit.glsl");
        ShaderResource common = new ShaderResource("minecraft", "shaders/include/oit_common.glsl");
        Map<ShaderResource, String> sources = Map.of(
                ROOT, "#version 330\n#include <minecraft:oit.glsl>\nvoid main() {}\n",
                oit, "#ifndef OIT\n#define OIT\n    #include <minecraft:oit_common.glsl>\n#endif\n",
                common, "float oit_weight = 1.0;\n"
        );

        String source = reader(sources).read(ROOT);

        assertTrue(source.contains("float oit_weight = 1.0;"));
        assertFalse(source.contains("#include"));
    }

    @Test
    void importsEachResourceOnce() throws Exception {
        ShaderResource fog = new ShaderResource("minecraft", "shaders/include/fog.glsl");
        Map<ShaderResource, String> sources = Map.of(
                ROOT, "#version 330\n#moj_import <minecraft:fog.glsl>\n#moj_import <minecraft:fog.glsl>\n",
                fog, "#version 330\nfloat fog_value = 1.0;\n"
        );

        String source = reader(sources).read(ROOT);

        assertEquals(1, occurrences(source, "float fog_value = 1.0;"));
        assertTrue(source.contains("/*#moj_import <minecraft:fog.glsl>*/"));
    }

    @Test
    void reexpandsImportFirstSeenInsideConditionalBlock() throws Exception {
        ShaderResource oit = new ShaderResource("minecraft", "shaders/include/oit_common.glsl");
        ShaderResource projection = new ShaderResource("minecraft", "shaders/include/projection.glsl");
        Map<ShaderResource, String> sources = Map.of(
                ROOT, """
                        #version 330
                        #ifdef OIT
                        #include <minecraft:oit_common.glsl>
                        #endif
                        #include <minecraft:projection.glsl>
                        void main() {}
                        """,
                oit, "#include <minecraft:projection.glsl>\n",
                projection, "layout(std140) uniform Projection { mat4 ProjMat; };\n"
        );

        String source = reader(sources).read(ROOT);

        assertEquals(1, occurrences(active(source, Set.of()), "uniform Projection"));
        assertEquals(1, occurrences(active(source, Set.of("OIT")), "uniform Projection"));
    }

    @Test
    void dropsImportsAfterAnUnconditionalExpansion() throws Exception {
        ShaderResource fog = new ShaderResource("minecraft", "shaders/include/fog.glsl");
        Map<ShaderResource, String> sources = Map.of(
                ROOT, """
                        #version 330
                        #ifdef GLINT
                        #include <minecraft:fog.glsl>
                        #endif
                        #include <minecraft:fog.glsl>
                        #include <minecraft:fog.glsl>
                        void main() {}
                        """,
                fog, "float fog_value = 1.0;\n"
        );

        String source = reader(sources).read(ROOT);

        assertEquals(2, occurrences(source, "float fog_value = 1.0;"));
        assertEquals(1, occurrences(source, "/*#include <minecraft:fog.glsl>*/"));
        assertEquals(1, occurrences(active(source, Set.of()), "float fog_value = 1.0;"));
        assertEquals(1, occurrences(active(source, Set.of("GLINT")), "float fog_value = 1.0;"));
    }

    @Test
    void guardsImportsNestedInsideAConditionalExpansion() throws Exception {
        ShaderResource glint = new ShaderResource("minecraft", "shaders/include/glint.glsl");
        ShaderResource globals = new ShaderResource("minecraft", "shaders/include/globals.glsl");
        Map<ShaderResource, String> sources = Map.of(
                ROOT, """
                        #version 330
                        #ifdef GLINT
                        #include <minecraft:glint.glsl>
                        #endif
                        #include <minecraft:globals.glsl>
                        void main() {}
                        """,
                glint, "#include <minecraft:globals.glsl>\nfloat glint_value = GlintAlpha;\n",
                globals, "layout(std140) uniform Globals { float GlintAlpha; };\n"
        );

        String source = reader(sources).read(ROOT);

        assertEquals(1, occurrences(active(source, Set.of()), "uniform Globals"));
        assertEquals(1, occurrences(active(source, Set.of("GLINT")), "uniform Globals"));
    }

    @Test
    void ignoresCommentedImports() throws Exception {
        Map<ShaderResource, String> sources = Map.of(
                ROOT, """
                        #version 330
                        /*
                        #moj_import <minecraft:fog.glsl>
                        */
                        void main() {}
                        """
        );

        String source = reader(sources).read(ROOT);

        assertTrue(source.contains("#moj_import <minecraft:fog.glsl>"));
    }

    @Test
    void reportsCyclicImports() {
        ShaderResource child = new ShaderResource("shaderlink", "shaders/core/child.glsl");
        Map<ShaderResource, String> sources = Map.of(
                ROOT, "#version 330\n#moj_import \"child.glsl\"\n",
                child, "#version 330\n#moj_import \"main.vsh\"\n"
        );

        ShaderImportException exception = assertThrows(
                ShaderImportException.class,
                () -> reader(sources).read(ROOT)
        );

        assertEquals(
                "Cyclic shader import: shaderlink:shaders/core/main.vsh -> "
                        + "shaderlink:shaders/core/child.glsl -> shaderlink:shaders/core/main.vsh",
                exception.getMessage()
        );
    }

    @Test
    void rejectsPathsOutsideResourceRoot() {
        Map<ShaderResource, String> sources = Map.of(
                ROOT, "#version 330\n#moj_import \"../../../outside.glsl\"\n"
        );

        assertThrows(ShaderImportException.class, () -> reader(sources).read(ROOT));
    }

    @Test
    void limitsImportDepth() {
        Map<ShaderResource, String> sources = new HashMap<>();
        for (int index = 0; index < 65; index++) {
            ShaderResource resource = resource(index);
            String source = index == 64
                    ? "#version 330\n"
                    : "#version 330\n#moj_import \"" + (index + 1) + ".glsl\"\n";
            sources.put(resource, source);
        }

        ShaderImportException exception = assertThrows(
                ShaderImportException.class,
                () -> reader(sources).read(resource(0))
        );

        assertTrue(exception.getMessage().startsWith("Shader import depth exceeds 64"));
    }

    @Test
    void reportsMissingImportedResource() {
        Map<ShaderResource, String> sources = Map.of(
                ROOT, "#version 330\n#moj_import <minecraft:fog.glsl>\n"
        );

        ShaderImportException exception = assertThrows(
                ShaderImportException.class,
                () -> reader(sources).read(ROOT)
        );

        assertEquals(
                "Could not import minecraft:shaders/include/fog.glsl from shaderlink:shaders/core/main.vsh",
                exception.getMessage()
        );
    }

    private static MojangShaderImportReader reader(Map<ShaderResource, String> sources) {
        return new MojangShaderImportReader(resource -> {
            String source = sources.get(resource);
            if (source == null) {
                throw new FileNotFoundException(resource.toString());
            }
            return source;
        });
    }

    private static ShaderResource resource(int index) {
        return new ShaderResource("shaderlink", "shaders/core/" + index + ".glsl");
    }

    private static long activeVersionCount(String source) {
        return source.lines().filter(line -> line.startsWith("#version")).count();
    }

    private static int occurrences(String source, String value) {
        return source.split(Pattern.quote(value), -1).length - 1;
    }

    /**
     * Lines a compiler would keep for the given macros. Only handles {@code #ifdef}, {@code #ifndef},
     * {@code #endif} and {@code #define}, which is all the import tests produce.
     */
    private static String active(String source, Set<String> initialDefines) {
        Set<String> defines = new HashSet<>(initialDefines);
        Deque<Boolean> stack = new ArrayDeque<>();
        StringBuilder result = new StringBuilder();
        for (String line : source.split("\n")) {
            String directive = line.strip();
            boolean enabled = !stack.contains(false);
            if (directive.startsWith("#ifdef ")) {
                stack.push(defines.contains(directive.substring(7).strip()));
            } else if (directive.startsWith("#ifndef ")) {
                stack.push(!defines.contains(directive.substring(8).strip()));
            } else if (directive.equals("#endif")) {
                stack.pop();
            } else if (directive.startsWith("#define ") && enabled) {
                defines.add(directive.substring(8).strip().split("[\\t ]+")[0]);
            } else if (enabled) {
                result.append(line).append('\n');
            }
        }
        return result.toString();
    }
}
