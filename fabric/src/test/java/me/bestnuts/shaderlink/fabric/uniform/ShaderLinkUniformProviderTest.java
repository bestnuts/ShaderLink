package me.bestnuts.shaderlink.fabric.uniform;

import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.api.uniform.UniformBlockDefinition;
import me.bestnuts.shaderlink.api.uniform.UniformField;
import me.bestnuts.shaderlink.api.uniform.UniformFieldType;
import me.bestnuts.shaderlink.common.shader.MojangShaderImportReader;
import me.bestnuts.shaderlink.common.shader.ShaderSourceLoader;
import me.bestnuts.shaderlink.common.shader.ShaderStage;
import me.bestnuts.shaderlink.common.shader.binding.GlslBindingAnalyzer;
import me.bestnuts.shaderlink.common.shader.binding.ShaderUniformBlockBinding;
import me.bestnuts.shaderlink.common.uniform.EncodedUniformBlock;
import me.bestnuts.shaderlink.common.uniform.UniformBlockEncoder;
import me.bestnuts.shaderlink.common.uniform.UniformRegistryImpl;
import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ShaderLinkUniformProviderTest {

    private final UniformBlockEncoder encoder = new UniformBlockEncoder();

    @Test
    void encodesWorldStateAndEmptyFallback() {
        WorldUniformState state = new WorldUniformState(
                true,
                6_000,
                4,
                0.25F,
                1.5F,
                0.4F,
                0.2F,
                7
        );
        EncodedUniformBlock encoded = encoder.encode(new ShaderLinkWorldUniformProvider(() -> state));
        EncodedUniformBlock empty = encoder.encode(new ShaderLinkWorldUniformProvider(() -> WorldUniformState.EMPTY));

        assertEquals(1, integer(encoded, "HasWorld"));
        assertEquals(6_000, integer(encoded, "DayTimeTicks"));
        assertEquals(4, integer(encoded, "Day"));
        assertEquals(0.25F, decimal(encoded, "DayTime"));
        assertEquals(1.5F, decimal(encoded, "DeltaTicks"));
        assertEquals(0.4F, decimal(encoded, "RainLevel"));
        assertEquals(0.2F, decimal(encoded, "ThunderLevel"));
        assertEquals(7, integer(encoded, "SkyDarken"));
        assertEquals(0, integer(empty, "HasWorld"));
    }

    @Test
    void encodesPlayerStateAndEmptyFallback() {
        PlayerUniformState state = new PlayerUniformState(
                true,
                12,
                64,
                -5,
                0.5F,
                0.0F,
                0.75F,
                90.0F,
                -15.0F,
                18.0F,
                20.0F,
                2.0F,
                16.0F,
                5.0F,
                8.0F,
                0.75F,
                12,
                280,
                300
        );
        EncodedUniformBlock encoded = encoder.encode(new ShaderLinkPlayerUniformProvider(() -> state));
        EncodedUniformBlock empty = encoder.encode(new ShaderLinkPlayerUniformProvider(() -> PlayerUniformState.EMPTY));

        assertEquals(1, integer(encoded, "HasPlayer"));
        assertEquals(12, integerVector(encoded, "BlockPosition", 0));
        assertEquals(64, integerVector(encoded, "BlockPosition", 1));
        assertEquals(-5, integerVector(encoded, "BlockPosition", 2));
        assertEquals(0.5F, vector(encoded, "PositionOffset", 0));
        assertEquals(0.0F, vector(encoded, "PositionOffset", 1));
        assertEquals(0.75F, vector(encoded, "PositionOffset", 2));
        assertEquals(90.0F, vector(encoded, "ViewRotation", 0));
        assertEquals(-15.0F, vector(encoded, "ViewRotation", 1));
        assertEquals(18.0F, decimal(encoded, "Health"));
        assertEquals(20.0F, decimal(encoded, "MaxHealth"));
        assertEquals(2.0F, decimal(encoded, "Absorption"));
        assertEquals(16.0F, decimal(encoded, "Hunger"));
        assertEquals(5.0F, decimal(encoded, "Saturation"));
        assertEquals(8.0F, decimal(encoded, "Armor"));
        assertEquals(0.75F, decimal(encoded, "ExperienceProgress"));
        assertEquals(12, integer(encoded, "ExperienceLevel"));
        assertEquals(280, integer(encoded, "Air"));
        assertEquals(300, integer(encoded, "MaxAir"));
        assertEquals(0, integer(empty, "HasPlayer"));
    }

    @Test
    void keepsJavaDefinitionsAndGlslIncludesIdentical() {
        assertSchema("world.glsl", ShaderLinkWorldUniformProvider.DEFINITION);
        assertSchema("player.glsl", ShaderLinkPlayerUniformProvider.DEFINITION);
        assertSchema("camera.glsl", ShaderLinkCameraUniformProvider.DEFINITION);
    }

    @Test
    void encodesEveryCameraPerspective() {
        assertCamera(CameraPerspective.FIRST_PERSON, 0, 1, 0, 0);
        assertCamera(CameraPerspective.THIRD_PERSON_BACK, 1, 0, 1, 0);
        assertCamera(CameraPerspective.THIRD_PERSON_FRONT, 2, 0, 0, 1);
    }

    @Test
    void registersDefaultBlocks() {
        UniformRegistryImpl registry = new UniformRegistryImpl();

        ShaderLinkDefaultUniforms.register(registry, level -> 0L);

        assertNotNull(registry.provider("ShaderLinkWorld"));
        assertNotNull(registry.provider("ShaderLinkPlayer"));
        assertNotNull(registry.provider("ShaderLinkCamera"));
        assertEquals(3, registry.providers().size());
    }

    private void assertCamera(
            CameraPerspective perspective,
            int id,
            int firstPerson,
            int thirdPersonBack,
            int thirdPersonFront
    ) {
        EncodedUniformBlock encoded = encoder.encode(new ShaderLinkCameraUniformProvider(() -> perspective));

        assertEquals(id, integer(encoded, "Perspective"));
        assertEquals(firstPerson, integer(encoded, "IsFirstPerson"));
        assertEquals(thirdPersonBack, integer(encoded, "IsThirdPersonBack"));
        assertEquals(thirdPersonFront, integer(encoded, "IsThirdPersonFront"));
    }

    private void assertSchema(String include, UniformBlockDefinition definition) {
        ShaderResource resource = ShaderResource.parse("shaderlink:shaders/include/" + include);
        ShaderSourceLoader sourceLoader = new ShaderSourceLoader(new MojangShaderImportReader(this::read));
        ShaderUniformBlockBinding binding = new GlslBindingAnalyzer()
                .analyze(sourceLoader.load(resource, ShaderStage.FRAGMENT))
                .uniformBlocks()
                .getFirst();

        assertEquals(definition.name(), binding.name());
        assertEquals(signature(definition), binding.signature());
    }

    private String signature(UniformBlockDefinition definition) {
        String fields = definition.fields().stream()
                .map(this::declaration)
                .collect(Collectors.joining(" "));
        return definition.name() + " { " + fields + " }";
    }

    private String declaration(UniformField field) {
        return glslType(field.type()) + " " + field.name() + " ;";
    }

    private String glslType(UniformFieldType type) {
        return switch (type) {
            case FLOAT -> "float";
            case INT -> "int";
            case VEC2 -> "vec2";
            case IVEC2 -> "ivec2";
            case VEC3 -> "vec3";
            case IVEC3 -> "ivec3";
            case VEC4 -> "vec4";
            case IVEC4 -> "ivec4";
            case MAT4 -> "mat4";
        };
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

    private int integer(EncodedUniformBlock block, String field) {
        return data(block).getInt(block.layout().offset(field));
    }

    private float decimal(EncodedUniformBlock block, String field) {
        return data(block).getFloat(block.layout().offset(field));
    }

    private float vector(EncodedUniformBlock block, String field, int component) {
        return data(block).getFloat(block.layout().offset(field) + component * Float.BYTES);
    }

    private int integerVector(EncodedUniformBlock block, String field, int component) {
        return data(block).getInt(block.layout().offset(field) + component * Integer.BYTES);
    }

    private ByteBuffer data(EncodedUniformBlock block) {
        return block.data().duplicate().order(java.nio.ByteOrder.nativeOrder());
    }
}
