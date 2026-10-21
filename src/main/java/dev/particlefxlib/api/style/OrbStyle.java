package dev.particlefxlib.api.style;

import java.util.Objects;

/** Reusable appearance, independent of color, size and motion. Safe on either side. */
public record OrbStyle(Shape shape, float opacity, TrailStyle trail, float sharpness) {
    // Codes are part of the shader vertex format. Keep existing values stable.
    public enum Shape {
        FLOWING(0), GLOW(1), RING(2), SPARK(3), MIST(4);

        private final int code;
        Shape(int code) { this.code = code; }
        public int code() { return code; }
    }

    public static final OrbStyle DEFAULT = new OrbStyle(Shape.FLOWING, 1, TrailStyle.DEFAULT);
    public static final OrbStyle GLOW = new OrbStyle(Shape.GLOW, 1, TrailStyle.WISP);
    public static final OrbStyle RING = new OrbStyle(Shape.RING, 1, TrailStyle.NONE);
    public static final OrbStyle SPARK = new OrbStyle(Shape.SPARK, 1, TrailStyle.WISP);
    /** Low-opacity billows with no wake; suitable for overlapping colored clouds. */
    public static final OrbStyle MIST = new OrbStyle(Shape.MIST, .5f, TrailStyle.NONE);

    public OrbStyle {
        ParticleAppearance.checkedSharpness(sharpness);
        Objects.requireNonNull(shape, "shape");
        Objects.requireNonNull(trail, "trail");
        if (!Float.isFinite(opacity) || opacity < 0 || opacity > 1) {
            throw new IllegalArgumentException("Opacity must be between 0 and 1");
        }
    }

    /** Original constructor keeps the original soft profile. */
    public OrbStyle(Shape shape, float opacity, TrailStyle trail) { this(shape, opacity, trail, 1); }

    public OrbStyle withTrail(TrailStyle trail) { return new OrbStyle(shape, opacity, trail, sharpness); }
    public OrbStyle withOpacity(float opacity) { return new OrbStyle(shape, opacity, trail, sharpness); }
    public OrbStyle withSharpness(float sharpness) { return new OrbStyle(shape, opacity, trail, sharpness); }
}
