package me.bestnuts.shaderlink.common.uniform;

import me.bestnuts.shaderlink.api.uniform.UniformBlockDefinition;
import me.bestnuts.shaderlink.api.uniform.UniformField;
import me.bestnuts.shaderlink.api.uniform.UniformFieldType;

import java.util.List;

public final class MinecraftUniformBlocks {

    public static final UniformBlockDefinition PROJECTION = UniformBlockDefinition.of(
            "Projection",
            field("ProjMat", UniformFieldType.MAT4)
    );

    public static final UniformBlockDefinition DYNAMIC_TRANSFORMS = UniformBlockDefinition.of(
            "DynamicTransforms",
            field("ModelViewMat", UniformFieldType.MAT4),
            field("ColorModulator", UniformFieldType.VEC4),
            field("ModelOffset", UniformFieldType.VEC3),
            field("TextureMat", UniformFieldType.MAT4)
    );

    public static final UniformBlockDefinition FOG = UniformBlockDefinition.of(
            "Fog",
            field("FogColor", UniformFieldType.VEC4),
            field("FogEnvironmentalStart", UniformFieldType.FLOAT),
            field("FogEnvironmentalEnd", UniformFieldType.FLOAT),
            field("FogRenderDistanceStart", UniformFieldType.FLOAT),
            field("FogRenderDistanceEnd", UniformFieldType.FLOAT),
            field("FogSkyEnd", UniformFieldType.FLOAT),
            field("FogCloudsEnd", UniformFieldType.FLOAT)
    );

    public static final UniformBlockDefinition GLOBALS = UniformBlockDefinition.of(
            "Globals",
            field("CameraBlockPos", UniformFieldType.IVEC3),
            field("CameraOffset", UniformFieldType.VEC3),
            field("ScreenSize", UniformFieldType.VEC2),
            field("GlintAlpha", UniformFieldType.FLOAT),
            field("GameTime", UniformFieldType.FLOAT),
            field("MenuBlurRadius", UniformFieldType.INT),
            field("UseRgss", UniformFieldType.INT)
    );

    public static final UniformBlockDefinition LIGHTING = UniformBlockDefinition.of(
            "Lighting",
            field("Light0_Direction", UniformFieldType.VEC3),
            field("Light1_Direction", UniformFieldType.VEC3)
    );

    public static final UniformBlockDefinition CHUNK_SECTION = UniformBlockDefinition.of(
            "ChunkSection",
            field("ModelViewMat", UniformFieldType.MAT4),
            field("ChunkVisibility", UniformFieldType.FLOAT),
            field("TextureSize", UniformFieldType.IVEC2),
            field("ChunkPosition", UniformFieldType.IVEC3)
    );

    public static final List<UniformBlockDefinition> ALL = List.of(
            PROJECTION,
            DYNAMIC_TRANSFORMS,
            FOG,
            GLOBALS,
            LIGHTING,
            CHUNK_SECTION
    );

    private MinecraftUniformBlocks() {
    }

    private static UniformField field(String name, UniformFieldType type) {
        return new UniformField(name, type);
    }
}
