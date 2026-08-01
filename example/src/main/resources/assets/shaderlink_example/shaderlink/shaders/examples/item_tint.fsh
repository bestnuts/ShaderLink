#version 330

#moj_import <shaderlink:world.glsl>
#moj_import <shaderlink:player.glsl>
#moj_import <shaderlink:camera.glsl>

uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 texCoord0;
out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor;
    if (color.a < 0.1) {
        discard;
    }

    float health = ShaderLinkPlayerData.HasPlayer == 1
        ? ShaderLinkPlayerData.Health / max(ShaderLinkPlayerData.MaxHealth, 1.0)
        : 1.0;
    float daylight = 0.8 + ShaderLinkWorldData.DayTime * 0.2;
    float perspective = ShaderLinkCameraData.IsFirstPerson == 1 ? 1.0 : 0.85;
    vec3 tint = vec3(0.1, 1.0, 0.8) * daylight * perspective;
    fragColor = vec4(mix(color.rgb, tint, 0.2 + health * 0.1), color.a * 0.45);
}
