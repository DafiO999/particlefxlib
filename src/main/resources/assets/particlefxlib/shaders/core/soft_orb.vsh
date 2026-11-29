#version 150

#moj_import <fog.glsl>
#moj_import <particlefxlib:orb_shapes.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in ivec2 UV2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;
uniform float GameTime;

out float vertexDistance;
out vec2 texCoord0;
out vec4 vertexColor;
flat out int material;
flat out int frame;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexDistance = fog_distance(Position, FogShape);
    // Accept historical grid metadata packed into U, while using the sheet's actual texels.
    texCoord0 = vec2(mod(UV0.x, 2.0), UV0.y);
    vertexColor = Color;
    material = UV2.y & 0x47FF;
    int shape = material >= 1032 && material < 1040 ? material - 1032 : (material >> 8) & 7;
    frame = orb_frame(GameTime, UV2.x & 4095, shape);
}
