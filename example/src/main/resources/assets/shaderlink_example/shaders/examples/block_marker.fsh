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
    vec4 atlasColor = shaderlink_atlas_fetch_uv(Sampler0, texCoord0);
    if (!shaderlink_marker_matches(atlasColor, vec4(1.0, 0.0, 1.0, 1.0), 0.01)) {
        discard;
    }

    vec4 color = texture(Sampler0, texCoord0) * vertexColor;
    float pulse = 0.75 + ShaderLinkWorldData.DayTime * 0.25;
    float health = ShaderLinkPlayerData.HasPlayer == 1
        ? ShaderLinkPlayerData.Health / max(ShaderLinkPlayerData.MaxHealth, 1.0)
        : 1.0;
    float perspective = ShaderLinkCameraData.IsFirstPerson == 1 ? 1.0 : 0.8;
    fragColor = vec4(
        mix(color.rgb, vec3(0.1, 1.0, 0.8) * pulse * perspective, 0.5 + health * 0.25),
        color.a
    );
}
