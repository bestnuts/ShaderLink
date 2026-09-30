#version 330

layout(std140) uniform ShaderLinkWorld {
    int HasWorld;
    int DayTimeTicks;
    int Day;
    float DayTime;
    float DeltaTicks;
    float RainLevel;
    float ThunderLevel;
    int SkyDarken;
} ShaderLinkWorldData;
