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

    @Test
    void discoversEntityBindingsFromMinecraftAssets() {
        ShaderBindings bindings = bindings("entity");

        assertEquals(
                List.of("Sampler1", "Sampler2", "Sampler0", "DissolveMaskSampler"),
                bindings.samplerNames()
        );
        assertEquals(
                List.of("Lighting", "Fog", "DynamicTransforms", "Projection"),
                bindings.uniformBlockNames()
        );
    }

    @Test
    void discoversTerrainAndSkyBindingsFromMinecraftAssets() {
        ShaderBindings terrain = bindings("terrain");
        ShaderBindings sky = bindings("sky");

        assertEquals(List.of("Sampler2", "Sampler0"), terrain.samplerNames());
        assertEquals(List.of("Fog", "Globals", "ChunkSection", "Projection"), terrain.uniformBlockNames());
        assertEquals(List.of(), sky.samplerNames());
        assertEquals(List.of("Fog", "DynamicTransforms", "Projection"), sky.uniformBlockNames());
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
