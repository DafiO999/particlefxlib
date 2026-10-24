// Constant across a puff: evaluate four trigonometric functions per vertex,
// then pass flat values to the fragment shader instead of repeating them per pixel.
vec4 orb_mist_state(float time, float seed) {
    float angle = seed * 6.2831853 + time * 0.12;
    vec2 breath = 0.07 * vec2(sin(time + seed * 9.0), cos(time * 0.8 + seed * 7.0));
    return vec4(cos(angle), sin(angle), breath);
}

// UVs are local to the quad. Shape 0 keeps the original flowing-orb material.
vec4 orb_shape(vec2 uv, vec3 tint, int shape, vec4 mistState) {
    vec2 p = uv * 2.0 - 1.0;
    if (shape == 4) {
        // Four overlapping soft lobes, not texture/noise lookups or ray marching.
        // Seeded rotation and slow breathing stop repeated puffs looking stamped.
        float c = mistState.x, s = mistState.y;
        p = mat2(c, -s, s, c) * p;
        float radiusSquared = dot(p, p);
        // The original feather is exactly zero here. Skip four exponentials
        // in these transparent corners without trimming any visible density.
        if (radiusSquared >= 1.0) return vec4(0.0);
        vec2 breath = mistState.zw;
        vec2 a = p - vec2(-0.28, 0.12) - breath;
        vec2 b = p - vec2(0.25, 0.18) + breath;
        vec2 d = p - vec2(0.02, -0.28);
        float density = 0.32 * exp(-4.5 * radiusSquared)
            + 0.34 * exp(-9.0 * dot(a, a))
            + 0.30 * exp(-8.0 * dot(b, b))
            + 0.30 * exp(-10.0 * dot(d, d));
        float feather = 1.0 - smoothstep(0.5, 1.0, radiusSquared);
        return vec4(mix(tint, vec3(1.0), 0.10 * density), density * feather);
    }
    float radius = length(p);
    float edge = 1.0 - smoothstep(0.72, 1.0, radius);
    float alpha;
    if (shape == 2) {
        alpha = exp(-180.0 * (radius - 0.58) * (radius - 0.58)) * edge;
    } else if (shape == 3) {
        float rays = exp(-22.0 * min(abs(p.x), abs(p.y)));
        alpha = (rays + 0.6 * exp(-35.0 * dot(p, p))) * exp(-3.0 * dot(p, p)) * edge;
    } else {
        alpha = exp(-4.5 * dot(p, p)) * edge;
    }
    // Material 5 is reserved for painted world surfaces, whose hot/cold colors are authored per vertex.
    return vec4(shape == 5 ? tint : mix(tint, vec3(1.0), 0.35 * exp(-12.0 * dot(p, p))), min(alpha, 1.0));
}
