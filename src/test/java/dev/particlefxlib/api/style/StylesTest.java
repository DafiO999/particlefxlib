package dev.particlefxlib.api.style;

import dev.particlefxlib.api.animation.OrbTrail;
import dev.particlefxlib.api.animation.OrbVector;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StylesTest {
    @Test void defaultStyleMatchesTheOriginalMaterialAndWake() {
        assertEquals(OrbStyle.Shape.FLOWING, OrbStyle.DEFAULT.shape());
        assertEquals(1, OrbStyle.DEFAULT.opacity());
        assertEquals(1, OrbStyle.DEFAULT.sharpness());
        assertEquals(1, OrbStyle.DEFAULT.trail().sharpness());
        assertEquals(new TrailStyle(5, .30f, .32f, 1.6f), OrbStyle.DEFAULT.trail());
        assertEquals(8, OrbStyle.DEFAULT.trail().historySize());
        assertFalse(TrailStyle.NONE.enabled());
    }

    @Test void sharpnessIsOptionalAndSurvivesOtherStyleEdits() {
        var sharp = OrbStyle.MIST.withSharpness(2.5f).withOpacity(.3f).withTrail(TrailStyle.RIBBON);
        assertEquals(2.5f, sharp.sharpness());
        assertEquals(1, OrbStyle.MIST.sharpness());
        assertEquals(1, new OrbStyle(OrbStyle.Shape.GLOW, .5f, TrailStyle.NONE).sharpness());
        assertEquals(1, new TrailStyle(5, .3f, .3f, 1).sharpness());
        assertEquals(.5f, TrailStyle.RIBBON.withSharpness(.5f).sharpness());
        for (float value : new float[]{0, .249f, 4.01f, Float.NaN, Float.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> OrbStyle.GLOW.withSharpness(value));
            assertThrows(IllegalArgumentException.class, () -> TrailStyle.WISP.withSharpness(value));
            assertThrows(IllegalArgumentException.class, () -> ParticleAppearance.setSharpness(value));
        }
        try {
            ParticleAppearance.setSharpness(.25f);
            assertEquals(.25f, ParticleAppearance.sharpness());
            ParticleAppearance.setSharpness(4);
            assertEquals(4, ParticleAppearance.sharpness());
        } finally { ParticleAppearance.setSharpness(1); }
    }

    @Test void longTrailsHaveEnoughBoundedHistoryAndResetOnTeleports() {
        var trail = new OrbTrail(TrailStyle.RIBBON.historySize());
        for (int tick = 1; tick <= 40; tick++) {
            trail.update(tick, new OrbVector(tick - 1, 0, 0), new OrbVector(tick, 0, 0));
        }
        assertEquals(15, trail.size());
        assertEquals(27.5, trail.sample(.5f, 12).x(), 1e-9);
        trail.update(41, new OrbVector(40, 0, 0), new OrbVector(100, 0, 0));
        assertEquals(100, trail.sample(.5f, 12).x());
    }

    @Test void invalidSettingsFailBeforeReachingRendering() {
        assertThrows(IllegalArgumentException.class, () -> new TrailStyle(33, .3f, .3f, 1));
        assertThrows(IllegalArgumentException.class, () -> new TrailStyle(5, Float.NaN, .3f, 1));
        assertThrows(IllegalArgumentException.class, () -> new TrailStyle(5, .3f, 2, 1));
        assertThrows(IllegalArgumentException.class, () -> new TrailStyle(5, .3f, .3f, 0));
        assertThrows(IllegalArgumentException.class, () -> OrbStyle.GLOW.withOpacity(Float.NaN));
        assertThrows(NullPointerException.class, () -> OrbStyle.GLOW.withTrail(null));
        assertThrows(IllegalArgumentException.class, () -> new OrbTrail(100));
    }
}
