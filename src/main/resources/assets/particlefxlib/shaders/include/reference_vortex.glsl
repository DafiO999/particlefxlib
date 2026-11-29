// The longitudinal coordinate travels with the current, including when speed is zero.
vec4 reference_vortex_glow(vec2 uv, vec3 tint) {
    vec2 a = abs(orb_pixel_cell(uv) * 2.0 - 1.0);
    float edge = max(a.x, a.y) + min(a.x, a.y) * 0.43;
    float core = step(edge, 0.38);
    return vec4(pixel_ink(tint, 0.47 + 0.38 * core), 0.17 * step(edge, 0.86) + 0.65 * core);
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

vec4 reference_vortex(vec2 uv, vec3 tint) {
    vec2 pixel = orb_pixel_cell(uv);
    float x = pixel.x * 2.0 - 1.0;
    float v = pixel.y;
    float drift = sin(v * 0.85);
    float crest = abs(x - 0.28 * drift);
    float edge = abs(x + 0.12 * drift);
    float foam = step(abs(x + 0.54 * drift), 0.11)
        * step(0.46, vortex_hash(vec2(floor(v * 5.0), sign(x))));
    float band = step(crest, 0.42);
    float core = step(crest, 0.16);
    float alpha = 0.16 * step(edge, 0.84) + 0.33 * band + 0.36 * core + 0.15 * foam;
    return vec4(pixel_ink(tint, 0.33 + 0.28 * band + 0.27 * core + 0.12 * foam), alpha);
}
