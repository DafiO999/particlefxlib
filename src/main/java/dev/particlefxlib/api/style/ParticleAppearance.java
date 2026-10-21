package dev.particlefxlib.api.style;

/** Engine-wide appearance. Set on the client thread; does not affect particle simulation. */
public final class ParticleAppearance {
    private static volatile float sharpness = 1;

    /** 1 preserves the original profiles, below 1 softens, above 1 sharpens. */
    public static float sharpness() { return sharpness; }

    /** Multiplies all local style sharpness values, including existing particles and spell paths. */
    public static void setSharpness(float value) { sharpness = checkedSharpness(value); }

    /** Shared validation for engine, particle, effect and trail settings. */
    public static float checkedSharpness(float value) {
        if (!Float.isFinite(value) || value < .25f || value > 4) {
            throw new IllegalArgumentException("Sharpness must be between 0.25 and 4 (1 keeps the original look)");
        }
        return value;
    }

    private ParticleAppearance() {}
}
