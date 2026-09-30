#version 330

layout(std140) uniform ShaderLinkCamera {
    int Perspective;
    int IsFirstPerson;
    int IsThirdPersonBack;
    int IsThirdPersonFront;
} ShaderLinkCameraData;
