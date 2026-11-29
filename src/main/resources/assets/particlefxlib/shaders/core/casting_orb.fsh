#version 150

#moj_import <fog.glsl>
#moj_import <particlefxlib:orb_shapes.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
flat in int orbShape;
flat in int frame;
out vec4 fragColor;

void main() {
    vec4 color = orb_sprite(Sampler0, texCoord0, vertexColor.rgb, orbShape, frame) * ColorModulator;
    color.a *= vertexColor.a;
    if (color.a < 0.002) discard;
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
