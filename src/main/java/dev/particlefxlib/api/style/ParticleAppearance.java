package dev.particlefxlib.api.style;

/**
 * Engine-wide appearance, including other mods using this library. Set on the client thread.
 * Prefer local builder/style options when styling one mod's effects.
 */
public final class ParticleAppearance {
    public static final float MIN_SHARPNESS=.25f, MAX_SHARPNESS=4;
    public static final float MIN_BLUR=1/MAX_SHARPNESS, MAX_BLUR=1/MIN_SHARPNESS;
    public static final float MIN_PIXELIZATION=0, MAX_PIXELIZATION=4;
    private static volatile float sharpness = 1;
    private static volatile float pixelization;

    /** 0 is smooth, .5 is fine, 1 is a 16-texel grid, 2 is coarse; maximum 4. */
    public static float pixelization() {return pixelization;}
    /**
     * Live minimum for all materials, from 0 to 4. The stronger local/global value wins.
     * Use {@link Pixelization} for named values; 0 removes the global override.
     */
    public static void setPixelization(float value) {pixelization=checkedPixelization(value);}
    public static float checkedPixelization(float value) {
        if(!Float.isFinite(value) || value<MIN_PIXELIZATION || value>MAX_PIXELIZATION)
            throw new IllegalArgumentException("Pixelization must be between 0 and 4 (0 keeps the smooth look)");
        return value;
    }

    /** 1 preserves the original profiles, below 1 softens, above 1 sharpens. */
    public static float sharpness() { return sharpness; }

    /** 1 is original, below 1 is sharper, above 1 is softer. Reciprocal of sharpness. */
    public static float blur() {return 1/sharpness;}

    /**
     * Sets the same engine control as setSharpness, using the menu's blur scale (0.25 to 4).
     * This is an alternative name/scale, not a second filter; the last setter wins.
     */
    public static void setBlur(float blur) {setSharpness(1/checkedBlur(blur));}

    /** Shared blur validation. Rejects out-of-range and non-finite values with the allowed range. */
    public static float checkedBlur(float blur) {
        if(!Float.isFinite(blur) || blur<MIN_BLUR || blur>MAX_BLUR)
            throw new IllegalArgumentException("Blur must be between 0.25 and 4 (1 keeps the original look)");
        return blur;
    }

    /** Multiplies all local style sharpness values, including existing particles and spell paths. */
    public static void setSharpness(float value) { sharpness = checkedSharpness(value); }

    /** Shared validation for engine, particle, effect and trail settings. */
    public static float checkedSharpness(float value) {
        if (!Float.isFinite(value) || value < MIN_SHARPNESS || value > MAX_SHARPNESS) {
            throw new IllegalArgumentException("Sharpness must be between 0.25 and 4 (1 keeps the original look)");
        }
        return value;
    }

    private ParticleAppearance() {}
}
