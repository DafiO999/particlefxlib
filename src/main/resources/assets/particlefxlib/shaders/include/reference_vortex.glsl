// Longitudinal coordinates travel with the current; no world-clock animation leaks into speed=0.
vec4 reference_vortex_glow(vec2 uv, vec3 tint, float pixels) {
    float radius = length(orb_pixel_uv(uv, pixels) * 2.0 - 1.0);
    return vec4(tint, exp(-5.0 * radius * radius) * (1.0 - smoothstep(0.72, 1.0, radius)));
}

float vortex_hash(vec2 p) {
    vec2 cell = mod(floor(p), 257.0);
    float stride = 1.0 + mod(cell.y * 31.0 + 16.0, 256.0);
    float index = mod(cell.x * stride + cell.y * 53.0 + 29.0, 257.0);
    // A fifth power permutes the residues modulo 257 and scrambles their order.
    float square = mod(index * index, 257.0);
    float fourth = mod(square * square, 257.0);
    return mod(fourth * index, 257.0) / 257.0;
}

float vortex_noise(vec2 p) {
    vec2 cell = floor(p), t = fract(p);
    t = t * t * (3.0 - 2.0 * t);
    return mix(mix(vortex_hash(cell), vortex_hash(cell + vec2(1.0, 0.0)), t.x),
               mix(vortex_hash(cell + vec2(0.0, 1.0)), vortex_hash(cell + vec2(1.0)), t.x), t.y);
}

float vortex_cloud(vec2 p) {
    return 0.57 * vortex_noise(p) + 0.28 * vortex_noise(p * 2.11 + 17.0)
         + 0.15 * vortex_noise(p * 4.3 - 9.0);
}

vec4 reference_vortex(vec2 uv, vec3 tint, float pixels) {
    float x = orb_pixel_uv(vec2(uv.x, 0.5), pixels).x * 2.0 - 1.0;
    float v = pixels > 0.0 ? floor(uv.y * 16.0 / pixels) * pixels / 16.0 : uv.y;
    float cloud = vortex_cloud(vec2(x * 3.2, v * 0.65));
    float edge = 1.0 - smoothstep(0.42, 1.0, abs(x) + 0.36 * (cloud - 0.5));
    float bend = x + 0.32 * (vortex_noise(vec2(v * 0.27, 2.3)) - 0.5) + 0.18 * sin(v * 0.8);
    float core = exp(-12.0 * bend * bend) * (0.58 + 0.60 * vortex_noise(vec2(v * 2.1, x * 3.0)));
    float threads = exp(-48.0 * pow(x - 0.58 * sin(v * 0.5 + cloud * 1.5), 2.0));
    float mist = exp(-2.3 * x * x) * (0.4 + 0.6 * cloud);
    float alpha = clamp(edge * (mist * 0.65 + core * 0.62 + threads * 0.30), 0.0, 1.0);
    vec3 rgb = mix(tint, vec3(0.92, 1.0, 1.0), clamp(core * 0.92 + threads * 0.42 + cloud * cloud * cloud * 0.30, 0.0, 1.0));
    return vec4(rgb, alpha);
}
