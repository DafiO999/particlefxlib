// UVs are local to the quad. Shape 0 keeps the original flowing-orb material.
vec4 orb_shape(vec2 uv, vec3 tint, int shape) {
    vec2 p = uv * 2.0 - 1.0;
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
    return vec4(mix(tint, vec3(1.0), 0.35 * exp(-12.0 * dot(p, p))), min(alpha, 1.0));
}
