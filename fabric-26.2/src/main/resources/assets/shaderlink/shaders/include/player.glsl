#version 330

layout(std140) uniform ShaderLinkPlayer {
    int HasPlayer;
    ivec3 BlockPosition;
    vec3 PositionOffset;
    vec2 ViewRotation;
    float Health;
    float MaxHealth;
    float Absorption;
    float Hunger;
    float Saturation;
    float Armor;
    float ExperienceProgress;
    int ExperienceLevel;
    int Air;
    int MaxAir;
} ShaderLinkPlayerData;
