package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.common.shader.MojangShaderImportReader;
import me.bestnuts.shaderlink.common.shader.ShaderSourceLoader;
import me.bestnuts.shaderlink.common.shader.ShaderStage;
import me.bestnuts.shaderlink.common.shader.binding.GlslBindingAnalyzer;
import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;
import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MinecraftCoreShaderBindingTest {

    private final ShaderSourceLoader sourceLoader = new ShaderSourceLoader(
            new MojangShaderImportReader(this::read)
    );
    private final GlslBindingAnalyzer analyzer = new GlslBindingAnalyzer();

    /*
     * The analysis does not evaluate preprocessor conditions, so it lists the samplers of every branch.
     * Vanilla core shaders carry order-independent transparency branches since 26.3, which is why the
     * OIT samplers appear alongside the regular ones.
     */
    private static final List<String> OIT_SAMPLERS = List.of("DepthBoundsSampler", "Coeff0", "Coeff1", "Coeff2", "Coeff3");

    @Test
    void discoversEntityBindingsFromMinecraftAssets() {
        ShaderBindings bindings = bindings("entity");

        assertEquals(
                concat(List.of("Sampler1", "Sampler2"), OIT_SAMPLERS, List.of("Sampler0", "DissolveMaskSampler", "GlintSampler")),
                bindings.samplerNames()
        );
        assertEquals(
                List.of("Lighting", "Fog", "DynamicTransforms", "Projection", "Globals"),
                bindings.uniformBlockNames()
        );
    }

    @Test
    void discoversTerrainAndSkyBindingsFromMinecraftAssets() {
        ShaderBindings terrain = bindings("terrain");
        ShaderBindings sky = bindings("sky");

        assertEquals(concat(List.of("Sampler2"), OIT_SAMPLERS, List.of("Sampler0")), terrain.samplerNames());
        assertEquals(
                List.of("Fog", "Globals", "Projection", "TerrainUniform", "ChunkSection"),
                terrain.uniformBlockNames()
        );
        assertEquals(List.of(), sky.samplerNames());
        assertEquals(List.of("Fog", "DynamicTransforms", "Projection"), sky.uniformBlockNames());
    }

    @SafeVarargs
    private static List<String> concat(List<String>... parts) {
        return java.util.Arrays.stream(parts).flatMap(List::stream).toList();
    }

    private ShaderBindings bindings(String name) {
        ShaderResource vertex = ShaderResource.parse("minecraft:shaders/core/" + name + ".vsh");
        ShaderResource fragment = ShaderResource.parse("minecraft:shaders/core/" + name + ".fsh");
        return analyzer.analyze(sourceLoader.load(vertex, ShaderStage.VERTEX))
                .merge(analyzer.analyze(sourceLoader.load(fragment, ShaderStage.FRAGMENT)));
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
