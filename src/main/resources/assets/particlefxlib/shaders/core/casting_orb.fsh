#version 150
#moj_import <fog.glsl>
#moj_import <particlefxlib:orb_flow.glsl>
#moj_import <particlefxlib:orb_shapes.glsl>
#moj_import <particlefxlib:orb_sharpness.glsl>
#moj_import <particlefxlib:orb_pixelization.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;
uniform float Sharpness;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
in float vertexDistance;
in vec4 vertexColor;
in vec2 flowPosition;
flat in float flowPhase;
flat in int orbShape;
flat in float edgeSharpness;
flat in vec4 mistState;
flat in float pixelization;
out vec4 fragColor;

void main() {
    vec2 position = pixelization > 0.0 ? (orb_pixel_uv(flowPosition / 5.4 + 0.5, pixelization) - 0.5) * 5.4 : flowPosition;
    if (orbShape > 0) {
        vec4 color = orb_shape(position / 5.4 + 0.5, vertexColor.rgb, orbShape, mistState);
        color.a = orb_edge_alpha(color.a, edgeSharpness, Sharpness) * vertexColor.a;
        if (color.a < 0.002) discard;
        fragColor = linear_fog(color * ColorModulator, vertexDistance, FogStart, FogEnd, FogColor);
        return;
    }
    OrbFlow flow = orb_flow(position,GameTime*1507.9644737+flowPhase,GameTime*376.9911184+flowPhase,0.20);
    float opacity = orb_edge_alpha(orb_opacity(flow),edgeSharpness,Sharpness)*vertexColor.a;
    if (opacity < 0.002) discard;
    vec3 milk = texture(Sampler0,vec2(0.5+orb_profile(flow),0.5)).rgb;
    vec4 color = vec4(orb_flow_color(milk,vertexColor.rgb,flow),opacity)*ColorModulator;
    fragColor = linear_fog(color,vertexDistance,FogStart,FogEnd,FogColor);
}
