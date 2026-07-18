package me.bestnuts.shaderlink.common.uniform;

import me.bestnuts.shaderlink.api.uniform.UniformBlockDefinition;
import me.bestnuts.shaderlink.api.uniform.UniformField;
import me.bestnuts.shaderlink.api.uniform.UniformFieldType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MinecraftUniformBlocksTest {

    @Test
    void definesProjectionAndDynamicTransforms() {
        assertEquals(
                List.of(field("ProjMat", UniformFieldType.MAT4)),
                MinecraftUniformBlocks.PROJECTION.fields()
        );
        assertEquals(
                List.of(
                        field("ModelViewMat", UniformFieldType.MAT4),
                        field("ColorModulator", UniformFieldType.VEC4),
                        field("ModelOffset", UniformFieldType.VEC3),
                        field("TextureMat", UniformFieldType.MAT4)
                ),
                MinecraftUniformBlocks.DYNAMIC_TRANSFORMS.fields()
        );
    }

    @Test
    void definesFogAndLighting() {
        assertEquals(
                List.of(
                        field("FogColor", UniformFieldType.VEC4),
                        field("FogEnvironmentalStart", UniformFieldType.FLOAT),
                        field("FogEnvironmentalEnd", UniformFieldType.FLOAT),
                        field("FogRenderDistanceStart", UniformFieldType.FLOAT),
                        field("FogRenderDistanceEnd", UniformFieldType.FLOAT),
                        field("FogSkyEnd", UniformFieldType.FLOAT),
                        field("FogCloudsEnd", UniformFieldType.FLOAT)
                ),
                MinecraftUniformBlocks.FOG.fields()
        );
        assertEquals(
                List.of(
                        field("Light0_Direction", UniformFieldType.VEC3),
                        field("Light1_Direction", UniformFieldType.VEC3)
                ),
                MinecraftUniformBlocks.LIGHTING.fields()
        );
    }

    @Test
    void definesGlobalsAndChunkSection() {
        assertEquals(
                List.of(
                        field("CameraBlockPos", UniformFieldType.IVEC3),
                        field("CameraOffset", UniformFieldType.VEC3),
                        field("ScreenSize", UniformFieldType.VEC2),
                        field("GlintAlpha", UniformFieldType.FLOAT),
                        field("GameTime", UniformFieldType.FLOAT),
                        field("MenuBlurRadius", UniformFieldType.INT),
                        field("UseRgss", UniformFieldType.INT)
                ),
                MinecraftUniformBlocks.GLOBALS.fields()
        );
        assertEquals(
                List.of(
                        field("ModelViewMat", UniformFieldType.MAT4),
                        field("ChunkVisibility", UniformFieldType.FLOAT),
                        field("TextureSize", UniformFieldType.IVEC2),
                        field("ChunkPosition", UniformFieldType.IVEC3)
                ),
                MinecraftUniformBlocks.CHUNK_SECTION.fields()
        );
    }

    @Test
    void exposesAllBlocksInImmutableOrder() {
        assertEquals(
                List.of("Projection", "DynamicTransforms", "Fog", "Globals", "Lighting", "ChunkSection"),
                MinecraftUniformBlocks.ALL.stream().map(UniformBlockDefinition::name).toList()
        );
        assertThrows(UnsupportedOperationException.class, () -> MinecraftUniformBlocks.ALL.clear());
    }

    private static UniformField field(String name, UniformFieldType type) {
        return new UniformField(name, type);
    }
}
