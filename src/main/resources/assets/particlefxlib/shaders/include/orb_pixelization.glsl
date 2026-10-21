// The grid belongs to each particle, so it moves with the effect rather than the screen.
float orb_pixel_strength(float code, float globalStrength) {
    float globalCode = globalStrength <= 0.0 ? 0.0 : max(1.0, floor(globalStrength * 64.0 + 0.5));
    return max(code, globalCode) / 64.0;
}

vec2 orb_pixel_uv(vec2 uv, float strength) {
    if (strength <= 0.0) return uv;
    float cells = clamp(floor(16.0 / strength + 0.5), 4.0, 128.0);
    // Keep a sample exactly on the core and spark axes, even on coarse grids.
    return clamp(floor((uv - 0.5) * cells + 0.5) / cells + 0.5, 0.0, 1.0);
}

