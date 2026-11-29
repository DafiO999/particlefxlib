package dev.particlefxlib.api.style;

/** Wake length in ticks, width relative to the orb, opacity and tail taper. */
public record TrailStyle(float ticks, float width, float opacity, float taper, float sharpness, float pixelization) {
    public static final TrailStyle DEFAULT = new TrailStyle(5, .30f, .32f, 1.6f);
    public static final TrailStyle TRACKED = new TrailStyle(5, .36f, .45f, 1.6f, 1, Pixelization.MINECRAFT);
    public static final TrailStyle NONE = new TrailStyle(0, 0, 0, 1.6f);
    public static final TrailStyle WISP = new TrailStyle(7, .18f, .20f, 2.4f);
    public static final TrailStyle RIBBON = new TrailStyle(12, .65f, .55f, .65f);

    public TrailStyle {
        ParticleAppearance.checkedSharpness(sharpness);
        ParticleAppearance.checkedPixelization(pixelization);
        if (!Float.isFinite(ticks + width + opacity + taper)
                || ticks < 0 || ticks > 32 || width < 0 || width > 4
                || opacity < 0 || opacity > 1 || taper <= 0 || taper > 8) {
            throw new IllegalArgumentException("Invalid trail style");
        }
    }

    /** Original constructor retains the existing cross-section. */
    public TrailStyle(float ticks, float width, float opacity, float taper) { this(ticks, width, opacity, taper, 1); }
    public TrailStyle(float ticks,float width,float opacity,float taper,float sharpness) {this(ticks,width,opacity,taper,sharpness,0);}

    /** 0.25 to 4; multiplies the owning orb's sharpness for native wakes. */
    public TrailStyle withSharpness(float sharpness) { return new TrailStyle(ticks, width, opacity, taper, sharpness, pixelization); }
    /** Current softness: 1 is original; larger is softer. */
    public float blur() {return 1/sharpness;}
    /** 0.25 to 4; alternative to withSharpness(1/blur), preserving all other settings. */
    public TrailStyle withBlur(float blur) {return withSharpness(1/ParticleAppearance.checkedBlur(blur));}
    /** Stores a legacy grid value from 0 to 4. The wake always uses its authored bands. */
    public TrailStyle withPixelization(float value) {return new TrailStyle(ticks,width,opacity,taper,sharpness,value);}

    public boolean enabled() { return ticks > 0 && width > 0 && opacity > 0; }

    /** History includes the current segment and an extra sample for interpolation. */
    public int historySize() { return Math.max(8, (int) Math.ceil(ticks) + 3); }
}
