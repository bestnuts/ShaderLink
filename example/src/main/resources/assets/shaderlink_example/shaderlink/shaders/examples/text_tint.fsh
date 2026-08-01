#version 330

#if !defined(IS_GUI) && !defined(IS_SEE_THROUGH)
#moj_import <minecraft:fog.glsl>
#endif

#moj_import <minecraft:dynamictransforms.glsl>

#if !defined(IS_BACKGROUND)
uniform sampler2D Sampler0;
#endif

#if !defined(IS_GUI) && !defined(IS_SEE_THROUGH)
in float sphericalVertexDistance;
in float cylindricalVertexDistance;
#endif

in vec4 vertexColor;
#if !defined(IS_BACKGROUND)
in vec2 texCoord0;
#endif
out vec4 fragColor;

void main() {
#if defined(IS_BACKGROUND)
    vec4 color = vertexColor;
#elif defined(IS_GRAYSCALE)
    vec4 color = texture(Sampler0, texCoord0).rrrr * vertexColor;
#else
    vec4 color = texture(Sampler0, texCoord0) * vertexColor;
#endif
    color *= ColorModulator;
    if (color.a < 0.1) {
        discard;
    }
    color.rgb = mix(color.rgb, vec3(1.0, 0.45, 0.15), 0.3);
#if defined(IS_GUI) || defined(IS_SEE_THROUGH)
    fragColor = vec4(color.rgb, color.a * 0.45);
#else
    fragColor = apply_fog(
        vec4(color.rgb, color.a * 0.45),
        sphericalVertexDistance,
        cylindricalVertexDistance,
        FogEnvironmentalStart,
        FogEnvironmentalEnd,
        FogRenderDistanceStart,
        FogRenderDistanceEnd,
        FogColor
    );
#endif
}
