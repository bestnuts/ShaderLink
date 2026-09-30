#version 330

#moj_import <minecraft:projection.glsl>

uniform sampler2D DepthSampler;

float shaderlink_depth(vec2 uv) {
    return texture(DepthSampler, uv).r;
}

bool shaderlink_has_geometry(float depth) {
    return depth > 0.000001;
}

vec3 shaderlink_view_position(vec2 uv, float depth) {
    vec4 clipPosition = vec4(uv * 2.0 - 1.0, depth, 1.0);
    vec4 viewPosition = inverse(ProjMat) * clipPosition;
    return viewPosition.xyz / viewPosition.w;
}

float shaderlink_view_distance(vec2 uv, float depth) {
    return length(shaderlink_view_position(uv, depth));
}
