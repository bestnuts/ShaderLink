#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:sample_lightmap.glsl>
#moj_import <minecraft:terrainglobals.glsl>
#ifndef MULTIDRAW_TERRAIN
#moj_import <minecraft:chunksection.glsl>
#endif

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
#ifdef MULTIDRAW_TERRAIN
in ivec3 ChunkPosition;
in float ChunkVisibility;
#endif

uniform sampler2D Sampler2;

out vec4 vertexColor;
out vec2 texCoord0;

void main() {
    vec3 position = Position + (ChunkPosition - CameraBlockPos) + CameraOffset;
    gl_Position = ProjMat * ModelViewMat * vec4(position, 1.0);
    vertexColor = Color * sample_lightmap(Sampler2, UV2);
    texCoord0 = UV0;
}
