package dev.particlefxlib.internal.render;

import dev.particlefxlib.api.style.ParticleAppearance;

/** Material seeds and IDs packed into the native vertex formats. */
public final class AppearanceData {
    /** Accepts legacy requests. Authored sprite texels use local UVs directly. */
    public static float pixelizationOffset(float value) {
        ParticleAppearance.checkedPixelization(value);
        return 0;
    }
    public static int sharpnessCode(float sharpness) {
        ParticleAppearance.checkedSharpness(sharpness);
        return 0;
    }

    public static int pack(int seed, int material, int sharpnessCode) {
        int low = (seed & 4095) | ((sharpnessCode & 15) << 12);
        int high = (material & 0x47FF) | ((sharpnessCode & 0x70) << 7) | ((sharpnessCode & 0x80) << 8);
        return low | (high << 16);
    }

    private AppearanceData() {}
}
