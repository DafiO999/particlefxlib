// Matches AppearanceData. Masking also works when Minecraft supplies signed short attributes.
float orb_decode_sharpness(ivec2 metadata) {
    int code = ((metadata.x >> 12) & 15) | ((metadata.y >> 7) & 112) | ((metadata.y >> 8) & 128);
    return code == 0 ? 1.0 : exp2(float(code - 1) / 63.5 - 2.0);
}

// Change profile contrast before lifetime, author opacity and fog. Zero stays zero;
// the current look is an exact bypass, including its faint edges and bright centers.
float orb_edge_alpha(float alpha, float localSharpness, float engineSharpness) {
    float sharpness = clamp(localSharpness * engineSharpness, 0.25, 4.0);
    if (sharpness == 1.0 || alpha <= 0.0 || alpha >= 1.0) return alpha;
    float inside = pow(alpha, sharpness);
    float outside = pow(1.0 - alpha, sharpness);
    return inside / (inside + outside);
}
