#version 150

#moj_import <fog.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in ivec2 UV2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;

out float vertexDistance;
out vec2 texCoord0;
out vec4 vertexColor;
flat out vec2 flowStyle;
flat out int orbShape;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexDistance = fog_distance(Position, FogShape);
    texCoord0 = UV0;
    // Orbs are always full-bright; no lightmap sampler is needed. This leaves
    // the Fabulous color/depth inputs within Minecraft's twelve texture slots.
    vertexColor = Color;
    // The full-bright material does not sample a lightmap. Native particle
    // vertices use that spare attribute for a stable seed and flow amount.
    orbShape = UV2.y >= 16384 ? (UV2.y - 16384) / 256 : 0;
    flowStyle = UV2.y >= 16384 ? vec2(float(UV2.x)/4096.0,float((UV2.y-16384) % 256)/255.0) : vec2(-1.0,0.0);
    if (UV2.y == 1024) flowStyle = vec2(-2.0,0.0);
}
