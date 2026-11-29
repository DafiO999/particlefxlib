package dev.particlefxlib.api.style;

import java.util.Objects;

/** Reusable material, opacity and wake settings. Sharpness and pixelization are legacy values. */
public record OrbStyle(Shape shape, float opacity, TrailStyle trail, float sharpness, float pixelization) {
    // Codes are part of the shader vertex format. Keep existing values stable.
    public enum Shape {
        FLOWING(0), GLOW(1), RING(2), SPARK(3), MIST(4), MOTE(6);

        private final int code;
        Shape(int code) { this.code = code; }
        public int code() { return code; }
    }

    public static final OrbStyle DEFAULT = new OrbStyle(Shape.FLOWING, 1, TrailStyle.DEFAULT);
    public static final OrbStyle GLOW = new OrbStyle(Shape.GLOW, 1, TrailStyle.WISP);
    public static final OrbStyle RING = new OrbStyle(Shape.RING, 1, TrailStyle.NONE);
    public static final OrbStyle SPARK = new OrbStyle(Shape.SPARK, 1, TrailStyle.WISP);
    /** Faceted, luminous seed with a small orbiting glint. */
    public static final OrbStyle MOTE = new OrbStyle(Shape.MOTE, 1, TrailStyle.WISP);
    /** Low-opacity billows with no wake; suitable for overlapping colored clouds. */
    public static final OrbStyle MIST = new OrbStyle(Shape.MIST, .5f, TrailStyle.NONE);

    public OrbStyle {
        ParticleAppearance.checkedSharpness(sharpness);
        ParticleAppearance.checkedPixelization(pixelization);
        Objects.requireNonNull(shape, "shape");
        Objects.requireNonNull(trail, "trail");
        if (!Float.isFinite(opacity) || opacity < 0 || opacity > 1) {
            throw new IllegalArgumentException("Opacity must be between 0 and 1");
        }
    }

    /** Default 16-texel pixel artwork and neutral sharpness. */
    public OrbStyle(Shape shape, float opacity, TrailStyle trail) { this(shape, opacity, trail, 1); }
    /** Default 16-texel pixel artwork with the given sharpness. */
    public OrbStyle(Shape shape, float opacity, TrailStyle trail, float sharpness) {
        this(shape, opacity, trail, sharpness, Pixelization.MINECRAFT);
    }

    public OrbStyle withTrail(TrailStyle trail) { return new OrbStyle(shape, opacity, trail, sharpness, pixelization); }
    public OrbStyle withOpacity(float opacity) { return new OrbStyle(shape, opacity, trail, sharpness, pixelization); }
    /** 0.25 to 4; 1 is original, smaller is softer, larger is sharper. Includes the wake. */
    public OrbStyle withSharpness(float sharpness) { return new OrbStyle(shape, opacity, trail, sharpness, pixelization); }
    /** Current softness on the menu's scale: 1 is original; larger is softer. */
    public float blur() {return 1/sharpness;}
    /** 0.25 to 4; 1 is original, smaller is sharper, larger is softer. Replaces sharpness with 1/blur. */
    public OrbStyle withBlur(float blur) {return withSharpness(1/ParticleAppearance.checkedBlur(blur));}
    /** Stores a legacy grid value from 0 to 4. The material renders with its authored grid. */
    public OrbStyle withPixelization(float value) {return new OrbStyle(shape,opacity,trail,sharpness,value);}
}
