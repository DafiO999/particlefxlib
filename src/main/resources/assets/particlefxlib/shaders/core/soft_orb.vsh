#version 150

#moj_import <fog.glsl>
#moj_import <particlefxlib:orb_sharpness.glsl>
#moj_import <particlefxlib:orb_shapes.glsl>
#moj_import <particlefxlib:orb_pixelization.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in ivec2 UV2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;
uniform float GameTime;
uniform float Pixelization;

out float vertexDistance;
out vec2 texCoord0;
out vec4 vertexColor;
flat out vec2 flowStyle;
flat out int orbShape;
flat out float edgeSharpness;
flat out vec4 mistState;
flat out float pixelization;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexDistance = fog_distance(Position, FogShape);
    float pixelCode = floor(UV0.x * 0.5);
    texCoord0 = vec2(UV0.x - pixelCode * 2.0, UV0.y);
    pixelization = orb_pixel_strength(pixelCode, Pixelization);
    // Orbs are always full-bright; no lightmap sampler is needed. This leaves
    // the Fabulous color/depth inputs within Minecraft's twelve texture slots.
    vertexColor = Color;
    // The full-bright material does not sample a lightmap. Native particle
    // vertices use that spare attribute for a stable seed and flow amount.
    int material = UV2.y & 0x47FF;
    bool nativeOrb = (material & 16384) != 0;
    orbShape = nativeOrb ? ((material >> 8) & 7) : 0;
    flowStyle = nativeOrb ? vec2(float(UV2.x & 4095)/4096.0,float(material & 255)/255.0) : vec2(-1.0,0.0);
    if (material == 1024) flowStyle = vec2(-2.0,0.0);
    if (material == 1025) flowStyle = vec2(-3.0,0.0);
    if (material == 1026) flowStyle = vec2(-4.0,0.0);
    edgeSharpness = orb_decode_sharpness(UV2);
    mistState = orbShape == 4 ? orb_mist_state(GameTime * 1200.0, flowStyle.x) : vec4(0.0);
}
