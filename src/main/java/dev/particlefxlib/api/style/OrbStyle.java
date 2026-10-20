package dev.particlefxlib.api.style;

import java.util.Objects;

/** Reusable appearance, independent of color, size and motion. Safe on either side. */
public record OrbStyle(Shape shape, float opacity, TrailStyle trail) {
    // Codes are part of the shader vertex format. Keep existing values stable.
    public enum Shape {
        FLOWING(0), GLOW(1), RING(2), SPARK(3);

        private final int code;
        Shape(int code) { this.code = code; }
        public int code() { return code; }
    }

    public static final OrbStyle DEFAULT = new OrbStyle(Shape.FLOWING, 1, TrailStyle.DEFAULT);
    public static final OrbStyle GLOW = new OrbStyle(Shape.GLOW, 1, TrailStyle.WISP);
    public static final OrbStyle RING = new OrbStyle(Shape.RING, 1, TrailStyle.NONE);
    public static final OrbStyle SPARK = new OrbStyle(Shape.SPARK, 1, TrailStyle.WISP);

    public OrbStyle {
        Objects.requireNonNull(shape, "shape");
        Objects.requireNonNull(trail, "trail");
        if (!Float.isFinite(opacity) || opacity < 0 || opacity > 1) {
            throw new IllegalArgumentException("Opacity must be between 0 and 1");
        }
    }

    public OrbStyle withTrail(TrailStyle trail) { return new OrbStyle(shape, opacity, trail); }
    public OrbStyle withOpacity(float opacity) { return new OrbStyle(shape, opacity, trail); }
}
