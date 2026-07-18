#version 330

ivec2 shaderlink_atlas_size(sampler2D atlas) {
    return textureSize(atlas, 0);
}

ivec2 shaderlink_atlas_texel(sampler2D atlas, vec2 atlasUv) {
    ivec2 size = shaderlink_atlas_size(atlas);
    return clamp(ivec2(floor(atlasUv * vec2(size))), ivec2(0), size - ivec2(1));
}

vec2 shaderlink_atlas_uv(sampler2D atlas, ivec2 texel) {
    ivec2 size = shaderlink_atlas_size(atlas);
    ivec2 bounded = clamp(texel, ivec2(0), size - ivec2(1));
    return (vec2(bounded) + 0.5) / vec2(size);
}

vec4 shaderlink_atlas_fetch(sampler2D atlas, ivec2 texel) {
    ivec2 size = shaderlink_atlas_size(atlas);
    ivec2 bounded = clamp(texel, ivec2(0), size - ivec2(1));
    return texelFetch(atlas, bounded, 0);
}

vec4 shaderlink_atlas_fetch_uv(sampler2D atlas, vec2 atlasUv) {
    return shaderlink_atlas_fetch(atlas, shaderlink_atlas_texel(atlas, atlasUv));
}

vec4 shaderlink_atlas_fetch_offset(sampler2D atlas, vec2 atlasUv, ivec2 texelOffset) {
    return shaderlink_atlas_fetch(atlas, shaderlink_atlas_texel(atlas, atlasUv) + texelOffset);
}

bool shaderlink_marker_matches(vec4 sampled, vec4 expected, float tolerance) {
    return all(lessThanEqual(abs(sampled - expected), vec4(tolerance)));
}

bool shaderlink_atlas_marker(
        sampler2D atlas,
        ivec2 markerTexel,
        vec4 expected,
        float tolerance
) {
    return shaderlink_marker_matches(
        shaderlink_atlas_fetch(atlas, markerTexel),
        expected,
        tolerance
    );
}
