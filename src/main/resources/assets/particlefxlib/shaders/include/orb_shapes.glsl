// The four columns of materials.png are frames. Rows share the OrbStyle shape
// codes, with the quality mote occupying row five (code five is a world surface).
int orb_frame(float gameTime, int seed, int shape) {
    // A spark cracks quickly. Mist rolls over more slowly between drawn billows.
    float framesPerDay = shape == 3 ? 12000.0 : shape == 4 ? 2400.0 : 4800.0;
    return (int(gameTime * framesPerDay) + (seed ^ (seed >> 2))) & 3;
}

vec4 orb_sprite(sampler2D sheet, vec2 uv, vec3 tint, int shape, int frame) {
    int row = min(shape, 4);
    if (shape == 6) row = 5;
    ivec2 cell = ivec2(clamp(floor(uv * 16.0), 0.0, 15.0));
    vec4 ink = texelFetch(sheet, ivec2(frame, row) * 16 + cell, 0);
    // Keep the authored color and contrast on white, and let dyed effects keep
    // their gameplay hue by weighting the texel's value more strongly when tinted.
    float shade = max(ink.r, max(ink.g, ink.b));
    float chroma = max(tint.r, max(tint.g, tint.b)) - min(tint.r, min(tint.g, tint.b));
    vec3 dyed = mix(tint, vec3(1.0), 0.34 * smoothstep(0.72, 1.0, shade)) * shade;
    return vec4(mix(ink.rgb * tint, dyed, chroma), ink.a);
}

vec2 orb_pixel_cell(vec2 uv) {
    return (floor(uv * 16.0) + 0.5) / 16.0;
}

vec3 pixel_ink(vec3 tint, float light) {
    return mix(tint * mix(0.46, 1.0, min(light * 2.0, 1.0)), vec3(1.0, 0.985, 0.94), max(0.0, 2.0 * light - 1.0));
}

vec4 orb_pixel_wake(vec2 uv, vec3 tint) {
    float x = abs(orb_pixel_cell(uv).x * 2.0 - 1.0);
    float rim = step(x, 0.82), band = step(x, 0.52), core = step(x, 0.23);
    return vec4(pixel_ink(tint, 0.31 + 0.18 * band + 0.35 * core), 0.18 * rim + 0.39 * band + 0.43 * core);
}

vec4 orb_volume(vec2 uv, vec3 tint, bool painted) {
    vec2 p = orb_pixel_cell(uv) * 2.0 - 1.0;
    float radius = dot(p, p);
    float alpha = 0.07 * step(radius, 0.62) + 0.27 * step(radius, 0.34) + 0.66 * step(radius, 0.15);
    return vec4(painted ? tint : mix(tint, vec3(1.0), 0.28 * step(radius, 0.12)), alpha);
}
