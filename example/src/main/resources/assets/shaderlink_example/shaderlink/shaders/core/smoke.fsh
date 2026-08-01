#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <shaderlink:world.glsl>
#moj_import <shaderlink:player.glsl>
#moj_import <shaderlink:camera.glsl>

uniform sampler2D Sampler0;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord);
    float dayPulse = 0.97 + 0.03 * sin(ShaderLinkWorldData.DayTime * 6.28318530718);
    float healthRatio = ShaderLinkPlayerData.HasPlayer == 1
        ? clamp(ShaderLinkPlayerData.Health / max(ShaderLinkPlayerData.MaxHealth, 1.0), 0.0, 1.0)
        : 1.0;
    vec3 lowHealthTint = mix(vec3(1.08, 0.88, 0.88), vec3(1.0), healthRatio);
    vec3 perspectiveTint = ShaderLinkCameraData.IsThirdPersonBack == 1
        ? vec3(0.97, 1.0, 1.05)
        : ShaderLinkCameraData.IsThirdPersonFront == 1
            ? vec3(1.05, 0.97, 0.97)
            : vec3(1.0);
    vec2 centered = gl_FragCoord.xy / ScreenSize - 0.5;
    float vignette = 1.0 - 0.08 * dot(centered, centered);
    color.rgb *= dayPulse * lowHealthTint * perspectiveTint * vignette;
    fragColor = color;
}
