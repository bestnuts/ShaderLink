#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec3 Normal;
in float LineWidth;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;

const float VIEW_SHRINK = 1.0 - (1.0 / 256.0);
const mat4 VIEW_SCALE = mat4(
    VIEW_SHRINK, 0.0, 0.0, 0.0,
    0.0, VIEW_SHRINK, 0.0, 0.0,
    0.0, 0.0, VIEW_SHRINK, 0.0,
    0.0, 0.0, 0.0, 1.0
);

void main() {
    vec4 start = ProjMat * VIEW_SCALE * ModelViewMat * vec4(Position, 1.0);
    vec4 end = ProjMat * VIEW_SCALE * ModelViewMat * vec4(Position + Normal, 1.0);
    vec3 startNdc = start.xyz / start.w;
    vec3 endNdc = end.xyz / end.w;
    vec2 direction = normalize((endNdc.xy - startNdc.xy) * ScreenSize);
    vec2 offset = vec2(-direction.y, direction.x) * LineWidth / ScreenSize;
    if (offset.x < 0.0) offset *= -1.0;
    gl_Position = gl_VertexID % 2 == 0
        ? vec4((startNdc + vec3(offset, 0.0)) * start.w, start.w)
        : vec4((startNdc - vec3(offset, 0.0)) * start.w, start.w);
    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    vertexColor = Color;
}
