#version 330

#moj_import <shaderlink:atlas.glsl>

uniform sampler2D Sampler0;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord);
    color.rgb *= vec3(0.98, 1.0, 1.03);
    fragColor = color;
}
