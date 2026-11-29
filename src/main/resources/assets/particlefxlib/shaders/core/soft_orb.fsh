#version 150

#moj_import <fog.glsl>
#moj_import <particlefxlib:orb_shapes.glsl>
#moj_import <particlefxlib:reference_vortex.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform sampler2D SceneColor0;
uniform sampler2D SceneDepth0;
uniform sampler2D SceneColor1;
uniform sampler2D SceneDepth1;
uniform sampler2D SceneColor2;
uniform sampler2D SceneDepth2;
uniform sampler2D SceneColor3;
uniform sampler2D SceneDepth3;
uniform sampler2D SceneColor4;
uniform sampler2D SceneDepth4;
uniform int SceneLayerCount;
uniform vec2 ScreenSize;
uniform sampler2D OpaqueDepth;
in float vertexDistance;
in vec2 texCoord0;
in vec4 vertexColor;
flat in int material;
flat in int frame;
out vec4 fragColor;

vec4 frontColors[5];
float frontDepths[5];
int frontCount = 0;

void frontLayer(vec4 color, float depth) {
    if (color.a <= 0.0 || depth >= gl_FragCoord.z) return;
    int index = frontCount++;
    // Farther overlays tint the orb first, followed by nearer overlays.
    while (index > 0 && depth > frontDepths[index - 1]) {
        frontColors[index] = frontColors[index - 1];
        frontDepths[index] = frontDepths[index - 1];
        index--;
    }
    frontColors[index] = color;
    frontDepths[index] = depth;
}

void main() {
    vec4 color;
    if (material == 1026) {
        color = reference_vortex_glow(texCoord0, vertexColor.rgb);
    } else if (material == 1025) {
        color = reference_vortex(texCoord0, vertexColor.rgb);
    } else if (material >= 1032 && material < 1040) {
        int tile = int(floor(texCoord0.y));
        int shape = material - 1032;
        vec2 uv = vec2(fract(texCoord0.y), texCoord0.x);
        color = orb_sprite(Sampler0, uv, vertexColor.rgb, shape, (frame + tile) & 3);
        color.a = min(1.0, color.a * 1.5);
    } else if (material == 1024 || (material & 16384) == 0) {
        color = orb_pixel_wake(texCoord0, vertexColor.rgb);
    } else {
        int shape = (material >> 8) & 7;
        color = shape == 5 || shape == 7 ? orb_volume(texCoord0, vertexColor.rgb, shape == 5)
            : orb_sprite(Sampler0, texCoord0, vertexColor.rgb, shape, frame);
    }
    color.a *= vertexColor.a;
    color *= ColorModulator;
    // Vanilla cuts off at 10% alpha, clipping the blur. Keep the sprite's faint outer pixels.
    if (color.a < 0.001) discard;
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
    if (SceneLayerCount > 0) {
        vec2 screenUv = gl_FragCoord.xy / ScreenSize;
        if (gl_FragCoord.z > texture(OpaqueDepth, screenUv).r + 0.0000001) discard;
        frontLayer(texture(SceneColor0, screenUv), texture(SceneDepth0, screenUv).r);
        frontLayer(texture(SceneColor1, screenUv), texture(SceneDepth1, screenUv).r);
        frontLayer(texture(SceneColor2, screenUv), texture(SceneDepth2, screenUv).r);
        frontLayer(texture(SceneColor3, screenUv), texture(SceneDepth3, screenUv).r);
        frontLayer(texture(SceneColor4, screenUv), texture(SceneDepth4, screenUv).r);
        for (int i = 0; i < frontCount; i++)
            fragColor.rgb = fragColor.rgb * (1.0 - frontColors[i].a) + frontColors[i].rgb;
    }
}
