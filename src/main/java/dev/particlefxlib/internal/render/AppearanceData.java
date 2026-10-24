package dev.particlefxlib.internal.render;

import dev.particlefxlib.api.style.ParticleAppearance;

/** Packs appearance into unused light/overlay bits without changing the existing vertex formats. */
public final class AppearanceData {
    /** U carries a constant integer offset, leaving all seed/sharpness/light bits intact. */
    public static float pixelizationOffset(float value) {
        ParticleAppearance.checkedPixelization(value);
        value=ParticleAppearance.localPixelization(value);
        return value==0 ? 0 : Math.max(1,Math.round(value*64))*2f;
    }
    public static int sharpnessCode(float sharpness) {
        ParticleAppearance.checkedSharpness(sharpness);
        sharpness=ParticleAppearance.localSharpness(sharpness);
        // Zero retains the exact legacy vertex data. Other codes cover .25 to 4 logarithmically.
        return sharpness == 1 ? 0 : 1 + (int) Math.round((Math.log(sharpness) / Math.log(2) + 2) * 63.5);
    }

    public static int pack(int seed, int material, int sharpnessCode) {
        int low = (seed & 4095) | ((sharpnessCode & 15) << 12);
        int high = (material & 0x47FF) | ((sharpnessCode & 0x70) << 7) | ((sharpnessCode & 0x80) << 8);
        return low | (high << 16);
    }

    private AppearanceData() {}
}
