#version 330

#moj_import <minecraft:dynamictransforms.glsl>

in vec4 vertexColor;
out vec4 fragColor;

void main() {
    vec4 color = vertexColor * ColorModulator;
    if (color.a == 0.0) {
        discard;
    }
    fragColor = vec4(mix(color.rgb, vec3(0.1, 0.8, 1.0), 0.25), color.a * 0.3);
}
