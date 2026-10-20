package dev.particlefxlib.api.animation;

import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import static dev.particlefxlib.api.animation.OrbEffect.Role.*;

/** Ready-to-play, silent presets. Each call returns an immutable, reusable effect. */
public final class OrbEffects {
    public static OrbEffect orbit(int color) {
        return OrbEffect.builder()
            .layer(OrbEffect.Layer.of(CORE, 1).size(.5f).color(color).build())
            .layer(OrbEffect.Layer.of(RING, 16).radius(1.2).size(.12f).color(color).build())
            .layer(OrbEffect.Layer.of(SATELLITE, 4).radius(1.6).size(.16f).color(color)
                .style(OrbStyle.GLOW.withTrail(TrailStyle.RIBBON)).build())
            .build();
    }

    public static OrbEffect vortex(int color) {
        return OrbEffect.builder(OrbTimeline.standard(16, 32, 24, 10, 28))
            .layer(OrbEffect.Layer.of(CORE, 1).size(.4f).color(color).style(OrbStyle.GLOW).build())
            .layer(OrbEffect.Layer.of(RING, 18).radius(1.4).tilt(.9).spin(.12, .002)
                .size(.14f).color(color).style(OrbStyle.SPARK.withTrail(TrailStyle.RIBBON)).build())
            .layer(OrbEffect.Layer.of(RING, 12).radius(.9).tilt(-.9).spin(-.10, -.001)
                .size(.18f).color(color).style(OrbStyle.RING).build())
            .build();
    }

    /** Immediate outward sparks and an expanding ring, lasting 28 ticks. */
    public static OrbEffect burst(int color) {
        return OrbEffect.builder(OrbTimeline.standard(1, 1, 1, 1, 24))
            .layer(OrbEffect.Layer.of(SPARK, 32).radius(.05).size(.13f).color(color)
                .style(OrbStyle.SPARK).life(28).build())
            .layer(OrbEffect.Layer.of(SHOCKWAVE, 20).radius(.05).size(.18f).color(color)
                .style(OrbStyle.GLOW).burst(.035, .03).life(20).build())
            .build();
    }

    private OrbEffects() {}
}
