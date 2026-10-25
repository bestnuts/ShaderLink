package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.common.shader.MojangShaderImportReader;
import me.bestnuts.shaderlink.common.shader.ShaderSource;
import me.bestnuts.shaderlink.common.shader.ShaderSourceLoader;
import me.bestnuts.shaderlink.common.shader.ShaderStage;
import me.bestnuts.shaderlink.common.shader.binding.GlslBindingAnalyzer;
import me.bestnuts.shaderlink.common.shader.binding.ProgramBindings;
import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;
import me.bestnuts.shaderlink.common.shader.preprocess.GlslPreprocessorEvaluator;
import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinecraftShaderEnvironmentsTest {

    private final ShaderSourceLoader sourceLoader = new ShaderSourceLoader(new MojangShaderImportReader(this::read));
    private final GlslPreprocessorEvaluator evaluator = new GlslPreprocessorEvaluator();

    @Test
    void definesVariantMacros() {
        String text = "#if defined(IS_GUI) && defined(IS_GRAYSCALE)\nbody\n#endif\n";
        String item = "#ifdef IS_FIRST_PERSON_ITEM\nbody\n#endif\n";

        assertTrue(evaluator.activeSource(
                text,
                MinecraftShaderEnvironments.forVariant(MinecraftProgramVariant.GUI_TEXT_GRAYSCALE)
        ).contains("body"));
        assertFalse(evaluator.activeSource(
                text,
                MinecraftShaderEnvironments.forVariant(MinecraftProgramVariant.GUI_TEXT)
        ).contains("body"));
        assertTrue(evaluator.activeSource(
                item,
                MinecraftShaderEnvironments.forVariant(MinecraftProgramVariant.ITEM_FIRST_PERSON)
        ).contains("body"));
        assertFalse(evaluator.activeSource(item, MinecraftShaderEnvironments.OPEN_GL).contains("body"));
    }

    @Test
    void keepsDriverMacrosUnknown() {
        String source = "#ifdef GL_ARB_shader_draw_parameters\nfirst\n#else\nsecond\n#endif\n";

        String result = evaluator.activeSource(
                source,
                MinecraftShaderEnvironments.forVariant(MinecraftProgramVariant.DEFAULT)
        );

        assertTrue(result.contains("first"));
        assertTrue(result.contains("second"));
    }

    @Test
    void dropsConditionalVanillaEntitySamplersForTheDefaultVariant() {
        ShaderSource vertex = sourceLoader.load(
                ShaderResource.parse("minecraft:shaders/core/entity.vsh"),
                ShaderStage.VERTEX
        );
        ShaderSource fragment = sourceLoader.load(
                ShaderResource.parse("minecraft:shaders/core/entity.fsh"),
                ShaderStage.FRAGMENT
        );
        ProgramBindings bindings = ProgramBindings.analyze(new GlslBindingAnalyzer(), vertex, fragment);
        ShaderBindings active = bindings.active(MinecraftShaderEnvironments.forVariant(MinecraftProgramVariant.DEFAULT));

        assertTrue(bindings.allBranches().samplerNames().contains("DissolveMaskSampler"));
        assertEquals(List.of("Sampler1", "Sampler2", "Sampler0"), active.samplerNames());
        assertDoesNotThrow(() -> new EntityShaderBindingPolicy().validate(active));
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
