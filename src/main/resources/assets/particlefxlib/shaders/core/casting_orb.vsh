#version 150
#moj_import <fog.glsl>
#moj_import <particlefxlib:orb_sharpness.glsl>
#moj_import <particlefxlib:orb_shapes.glsl>
#moj_import <particlefxlib:orb_pixelization.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;
uniform float GameTime;
uniform float Pixelization;
out float vertexDistance;
out vec4 vertexColor;
out vec2 flowPosition;
flat out float flowPhase;
flat out int orbShape;
flat out float edgeSharpness;
flat out vec4 mistState;
flat out float pixelization;

void main() {
    gl_Position = ProjMat*ModelViewMat*vec4(Position,1.0);
    vertexDistance = fog_distance(Position,FogShape);
    vertexColor = Color;
    float pixelCode = floor(UV0.x * 0.5);
    vec2 localUv = vec2(UV0.x - pixelCode * 2.0, UV0.y);
    pixelization = orb_pixel_strength(pixelCode, Pixelization);
    flowPosition = (localUv-0.5)*5.4;
    flowPhase = float(UV1.x & 4095)/4096.0*6.2831853072;
    orbShape = (UV1.y >> 8) & 7;
    edgeSharpness = orb_decode_sharpness(UV1);
    mistState = orbShape == 4 ? orb_mist_state(GameTime * 1200.0, flowPhase / 6.2831853) : vec4(0.0);
}
