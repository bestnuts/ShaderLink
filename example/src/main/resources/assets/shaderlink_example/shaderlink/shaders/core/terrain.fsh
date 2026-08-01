#version 330

#moj_import <shaderlink:depth.glsl>

uniform sampler2D Sampler0;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord);
    float depth = shaderlink_depth(texCoord);
    float geometry = float(shaderlink_has_geometry(depth));
    color.rgb *= mix(vec3(1.0), vec3(1.03, 1.0, 0.97), geometry);
    fragColor = color;
}
