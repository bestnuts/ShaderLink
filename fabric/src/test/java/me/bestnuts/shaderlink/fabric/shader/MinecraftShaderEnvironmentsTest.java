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
    void appliesVariantDefinesAndKeepsDeviceMacrosUnknown() {
        String source = """
                #ifdef MULTIDRAW_TERRAIN
                multidraw
                #endif
                #ifdef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
                zero_to_one
                #else
                negative_one_to_one
                #endif
                #ifdef VULKAN
                vulkan
                #endif
                """;

        String plain = evaluator.activeSource(source, MinecraftShaderEnvironments.spirv(MinecraftProgramVariant.DEFAULT));
        String multidraw = evaluator.activeSource(
                source,
                MinecraftShaderEnvironments.spirv(MinecraftProgramVariant.BLOCK_MULTIDRAW)
        );
        String openGl = evaluator.activeSource(source, MinecraftShaderEnvironments.OPEN_GL);

        assertFalse(plain.contains("multidraw\n"));
        assertTrue(multidraw.contains("multidraw\n"));
        assertTrue(plain.contains("zero_to_one"));
        assertTrue(plain.contains("negative_one_to_one"));
        assertTrue(plain.contains("vulkan\n"));
        assertFalse(openGl.contains("zero_to_one\n"));
        assertFalse(openGl.contains("vulkan\n"));
    }

    @Test
    void definesTextVariantMacros() {
        String source = "#if defined(IS_GUI) && defined(IS_GRAYSCALE)\nbody\n#endif\n";

        assertTrue(evaluator.activeSource(
                source,
                MinecraftShaderEnvironments.spirv(MinecraftProgramVariant.GUI_TEXT_GRAYSCALE)
        ).contains("body"));
        assertFalse(evaluator.activeSource(
                source,
                MinecraftShaderEnvironments.spirv(MinecraftProgramVariant.GUI_TEXT)
        ).contains("body"));
    }

    @Test
    void acceptsVanillaItemAndEntityShadersForTheDefaultVariant() {
        ShaderBindings item = defaultBindings("item");
        ShaderBindings entity = defaultBindings("entity");

        assertEquals(List.of("Sampler1", "Sampler2", "Sampler0"), item.samplerNames());
        assertEquals(List.of("Sampler1", "Sampler2", "Sampler0"), entity.samplerNames());
        assertDoesNotThrow(() -> new ItemShaderBindingPolicy(name -> false).validate(item));
        assertDoesNotThrow(() -> new EntityShaderBindingPolicy().validate(entity));
    }

    private ShaderBindings defaultBindings(String name) {
        ShaderSource vertex = sourceLoader.load(
                ShaderResource.parse("minecraft:shaders/core/" + name + ".vsh"),
                ShaderStage.VERTEX
        );
        ShaderSource fragment = sourceLoader.load(
                ShaderResource.parse("minecraft:shaders/core/" + name + ".fsh"),
                ShaderStage.FRAGMENT
        );
        return ProgramBindings.analyze(new GlslBindingAnalyzer(), vertex, fragment)
                .active(MinecraftShaderEnvironments.spirv(MinecraftProgramVariant.DEFAULT));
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
