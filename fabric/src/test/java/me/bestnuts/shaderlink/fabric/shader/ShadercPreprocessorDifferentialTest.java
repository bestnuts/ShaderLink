package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.common.shader.MojangShaderImportReader;
import me.bestnuts.shaderlink.common.shader.ShaderSource;
import me.bestnuts.shaderlink.common.shader.ShaderSourceLoader;
import me.bestnuts.shaderlink.common.shader.ShaderStage;
import me.bestnuts.shaderlink.common.shader.binding.GlslBindingAnalyzer;
import me.bestnuts.shaderlink.common.shader.binding.ShaderBindingException;
import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;
import me.bestnuts.shaderlink.common.shader.preprocess.GlslPreprocessorEvaluator;
import me.bestnuts.shaderlink.common.shader.preprocess.PreprocessorEnvironment;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.shaderc.Shaderc;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.JarURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Compares the preprocessor evaluator with shaderc, the compiler Minecraft 26.3 uses, on the vanilla core
 * shaders.
 *
 * <p>With every macro known, the bindings of the evaluated source must equal the bindings of shaderc's
 * preprocessed text. With the device macros left unknown, as {@link MinecraftShaderEnvironments} does,
 * the evaluated bindings must contain whatever shaderc keeps for any value of those macros.
 */
class ShadercPreprocessorDifferentialTest {

    private static final String CORE_SHADERS = "assets/minecraft/shaders/core/";
    private static final List<String> DEVICE_MACROS = List.of(
            "RENDERPEARL_DEPTH_IS_ZERO_TO_ONE",
            "RENDERPEARL_EXPLICIT_DEPTH_INVARIANCE",
            "RENDERPEARL_INSTANCE_INDEX_INCLUDES_BASE_INSTANCE"
    );
    private static final List<Map<String, String>> CONCRETE_ENVIRONMENTS = List.of(
            Map.of(),
            Map.of("GLINT", ""),
            Map.of("OIT", "", "OIT_ACCUMULATE", ""),
            Map.of("OIT", "", "OIT_TRANSMITTANCE", "", "OIT_ALPHA_ONLY", ""),
            Map.of("OIT", "", "OIT_DEPTH_BOUNDS", "", "OIT_ALPHA_ONLY", ""),
            Map.of("MULTIDRAW_TERRAIN", ""),
            Map.of("ALPHA_CUTOUT", "0.1", "RENDERPEARL_DEPTH_IS_ZERO_TO_ONE", "")
    );
    private static final List<MinecraftProgramVariant> VARIANTS = List.of(
            MinecraftProgramVariant.DEFAULT,
            MinecraftProgramVariant.BLOCK_MULTIDRAW,
            MinecraftProgramVariant.WORLD_TEXT,
            MinecraftProgramVariant.GUI_TEXT_GRAYSCALE
    );

    private static long compiler;

    private final ShaderSourceLoader sourceLoader = new ShaderSourceLoader(new MojangShaderImportReader(this::read));
    private final GlslPreprocessorEvaluator evaluator = new GlslPreprocessorEvaluator();
    private final GlslBindingAnalyzer analyzer = new GlslBindingAnalyzer();

    @BeforeAll
    static void initializeCompiler() {
        compiler = Shaderc.shaderc_compiler_initialize();
        assertTrue(compiler != MemoryUtil.NULL, "shaderc compiler could not be initialized");
    }

    @AfterAll
    static void releaseCompiler() {
        Shaderc.shaderc_compiler_release(compiler);
    }

    @Test
    void matchesShadercWhenEveryMacroIsKnown() throws IOException {
        int comparisons = 0;
        for (ShaderSource source : coreShaders()) {
            for (Map<String, String> macros : CONCRETE_ENVIRONMENTS) {
                PreprocessorEnvironment.Builder environment = PreprocessorEnvironment.builder();
                macros.forEach(environment::define);
                // Some combinations are never compiled and declare a binding twice; both sides must reject those.
                assertEquals(
                        outcome(() -> shadercBindings(source, macros)),
                        outcome(() -> evaluatedBindings(source, environment.build())),
                        () -> source.resource() + " with " + macros
                );
                comparisons++;
            }
        }
        assertTrue(comparisons > 100, "too few shaders compared: " + comparisons);
    }

    @Test
    void keepsEveryBindingShadercKeepsForAnyDeviceMacroValue() throws IOException {
        int comparisons = 0;
        for (ShaderSource source : coreShaders()) {
            for (MinecraftProgramVariant variant : VARIANTS) {
                ShaderBindings evaluated = evaluatedBindings(source, MinecraftShaderEnvironments.spirv(variant));
                for (boolean deviceMacrosDefined : List.of(false, true)) {
                    Map<String, String> macros = new LinkedHashMap<>();
                    variant.shaderDefines().forEach(name -> macros.put(name, ""));
                    if (deviceMacrosDefined) {
                        DEVICE_MACROS.forEach(name -> macros.put(name, ""));
                    }
                    ShaderBindings compiled = shadercBindings(source, macros);
                    assertTrue(
                            evaluated.samplerNames().containsAll(compiled.samplerNames())
                                    && evaluated.uniformBlockNames().containsAll(compiled.uniformBlockNames()),
                            () -> source.resource() + " " + variant + " dropped bindings: " + compiled + " vs " + evaluated
                    );
                    comparisons++;
                }
            }
        }
        assertTrue(comparisons > 100, "too few shaders compared: " + comparisons);
    }

    private static Object outcome(Supplier<ShaderBindings> bindings) {
        try {
            return bindings.get();
        } catch (ShaderBindingException exception) {
            return "rejected";
        }
    }

    private ShaderBindings evaluatedBindings(ShaderSource source, PreprocessorEnvironment environment) {
        return analyzer.analyze(new ShaderSource(
                source.resource(),
                source.stage(),
                evaluator.activeSource(source.content(), environment)
        ));
    }

    private ShaderBindings shadercBindings(ShaderSource source, Map<String, String> macros) {
        long options = Shaderc.shaderc_compile_options_initialize();
        try {
            Shaderc.shaderc_compile_options_set_target_env(
                    options,
                    Shaderc.shaderc_target_env_vulkan,
                    Shaderc.shaderc_env_version_vulkan_1_2
            );
            macros.forEach((name, value) -> Shaderc.shaderc_compile_options_add_macro_definition(options, name, value));
            long result = Shaderc.shaderc_compile_into_preprocessed_text(
                    compiler,
                    source.content(),
                    source.stage() == ShaderStage.VERTEX ? Shaderc.shaderc_vertex_shader : Shaderc.shaderc_fragment_shader,
                    source.resource().toString(),
                    "main",
                    options
            );
            try {
                if (Shaderc.shaderc_result_get_compilation_status(result) != Shaderc.shaderc_compilation_status_success) {
                    throw new IllegalStateException(
                            "shaderc could not preprocess " + source.resource() + ": "
                                    + Shaderc.shaderc_result_get_error_message(result)
                    );
                }
                String text = StandardCharsets.UTF_8.decode(Shaderc.shaderc_result_get_bytes(result)).toString();
                return analyzer.analyze(new ShaderSource(source.resource(), source.stage(), text));
            } finally {
                Shaderc.shaderc_result_release(result);
            }
        } finally {
            Shaderc.shaderc_compile_options_release(options);
        }
    }

    private List<ShaderSource> coreShaders() throws IOException {
        URL directory = getClass().getClassLoader().getResource(CORE_SHADERS + "entity.vsh");
        assertTrue(directory != null, "vanilla core shaders are not on the test classpath");
        List<ShaderSource> sources = new ArrayList<>();
        JarURLConnection connection = (JarURLConnection) directory.openConnection();
        try (JarFile jar = connection.getJarFile()) {
            jar.stream()
                    .map(entry -> entry.getName())
                    .filter(name -> name.startsWith(CORE_SHADERS) && (name.endsWith(".vsh") || name.endsWith(".fsh")))
                    .sorted()
                    .forEach(name -> sources.add(sourceLoader.load(
                            ShaderResource.parse("minecraft:" + name.substring("assets/minecraft/".length())),
                            name.endsWith(".vsh") ? ShaderStage.VERTEX : ShaderStage.FRAGMENT
                    )));
        }
        return sources;
    }

    private String read(ShaderResource resource) throws IOException {
        String path = "assets/" + resource.namespace() + "/" + resource.path();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(path)) {
            if (input == null) {
                throw new FileNotFoundException(path);
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
