#version 150

#moj_import <fog.glsl>
#moj_import <particlefxlib:orb_flow.glsl>
#moj_import <particlefxlib:orb_shapes.glsl>
#moj_import <particlefxlib:orb_sharpness.glsl>
#moj_import <particlefxlib:orb_pixelization.glsl>
#moj_import <particlefxlib:reference_vortex.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;
uniform float Sharpness;
uniform vec4 OrbSpriteBounds;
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
flat in vec2 flowStyle;
flat in int orbShape;
flat in float edgeSharpness;
flat in vec4 mistState;
flat in float pixelization;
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
    vec2 uv = orb_pixel_uv(texCoord0, pixelization);
    if (orbShape > 0) {
        color = orb_shape(uv, vertexColor.rgb, orbShape, mistState);
    } else if (flowStyle.x >= 0.0) {
        float phase = flowStyle.x*6.2831853072;
        float time = GameTime*1507.9644737+phase;
        OrbFlow flow = orb_flow((uv-0.5)*5.4,time,GameTime*376.9911184+phase,0.05+0.20*flowStyle.y);
        vec2 profileUv = mix(OrbSpriteBounds.xy,OrbSpriteBounds.zw,vec2(0.5+orb_profile(flow),0.5));
        vec3 milk = texture(Sampler0,profileUv).rgb;
        color = vec4(orb_flow_color(milk,vertexColor.rgb,flow),orb_opacity(flow));
    } else if (flowStyle.x < -3.5) {
        color = reference_vortex_glow(texCoord0, vertexColor.rgb, pixelization);
    } else if (flowStyle.x < -2.5) {
        color = reference_vortex(texCoord0, vertexColor.rgb, pixelization);
    } else if (flowStyle.x < -1.5) {
        // A continuous Gaussian cross-section keeps long wakes wispy rather
        // than turning their bright centers into solid, hard-edged ribbons.
        float crossSection = abs(uv.x*2.0-1.0);
        float feather = exp(-5.5*crossSection*crossSection)*(1.0-smoothstep(0.72,1.0,crossSection));
        color = vec4(mix(vec3(1.0),vertexColor.rgb,0.65),feather);
    } else {
        vec2 atlasUv = texCoord0;
        if (pixelization > 0.0) {
            vec2 localUv = (texCoord0 - OrbSpriteBounds.xy) / (OrbSpriteBounds.zw - OrbSpriteBounds.xy);
            atlasUv = mix(OrbSpriteBounds.xy, OrbSpriteBounds.zw, orb_pixel_uv(localUv, pixelization));
        }
        color = texture(Sampler0, atlasUv);
    // Match the large orbs: a milky core with the quality tint strongest at the soft edge.
    float tint = 0.18 + 0.82 * (1.0 - smoothstep(0.55, 0.98, color.a));
    color.rgb *= mix(vec3(1.0), vertexColor.rgb, tint);
    }
    color.a = orb_edge_alpha(color.a, edgeSharpness, Sharpness) * vertexColor.a;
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
