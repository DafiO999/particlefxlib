#version 150

#moj_import <fog.glsl>
#moj_import <particlefxlib:orb_shapes.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;
uniform float GameTime;

out float vertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;
flat out int orbShape;
flat out int frame;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexDistance = fog_distance(Position, FogShape);
    vertexColor = Color;
    texCoord0 = vec2(mod(UV0.x, 2.0), UV0.y);
    orbShape = (UV1.y >> 8) & 7;
    frame = orb_frame(GameTime, UV1.x & 4095, orbShape);
}
