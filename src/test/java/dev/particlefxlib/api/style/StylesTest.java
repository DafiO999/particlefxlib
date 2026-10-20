package dev.particlefxlib.api.style;

import dev.particlefxlib.api.animation.OrbTrail;
import dev.particlefxlib.api.animation.OrbVector;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StylesTest {
    @Test void defaultStyleMatchesTheOriginalMaterialAndWake() {
        assertEquals(OrbStyle.Shape.FLOWING, OrbStyle.DEFAULT.shape());
        assertEquals(1, OrbStyle.DEFAULT.opacity());
        assertEquals(new TrailStyle(5, .30f, .32f, 1.6f), OrbStyle.DEFAULT.trail());
        assertEquals(8, OrbStyle.DEFAULT.trail().historySize());
        assertFalse(TrailStyle.NONE.enabled());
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
