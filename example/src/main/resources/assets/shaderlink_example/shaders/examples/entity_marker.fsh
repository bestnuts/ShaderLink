#version 330

#moj_import <shaderlink:atlas.glsl>
#moj_import <shaderlink:world.glsl>
#moj_import <shaderlink:player.glsl>
#moj_import <shaderlink:camera.glsl>

uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 texCoord0;
out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor;
    ivec2 currentTexel = shaderlink_atlas_texel(Sampler0, texCoord0);
    vec4 neighbor = shaderlink_atlas_fetch(Sampler0, currentTexel + ivec2(1, 0));
    bool enabled = shaderlink_atlas_marker(
        Sampler0,
        ivec2(0, 0),
        vec4(1.0, 0.0, 1.0, 1.0),
        0.01
    );

    if (!enabled) {
        discard;
    }

    float health = ShaderLinkPlayerData.HasPlayer == 1
        ? ShaderLinkPlayerData.Health / max(ShaderLinkPlayerData.MaxHealth, 1.0)
        : 1.0;
    float daylight = 0.75 + ShaderLinkWorldData.DayTime * 0.25;
    float perspective = ShaderLinkCameraData.IsThirdPersonFront == 1 ? 0.5 : 1.0;
    vec3 effect = (vec3(0.1, 1.0, 0.8) + neighbor.rgb * 0.25) * daylight * perspective;
    color.rgb = mix(color.rgb, effect, 0.35 + health * 0.35);
    fragColor = color;
}
