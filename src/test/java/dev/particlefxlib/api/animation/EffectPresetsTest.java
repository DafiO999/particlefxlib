package dev.particlefxlib.api.animation;

import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EffectPresetsTest {
    @Test void everyPresetSimulatesToExpiryWithinTheExistingBudget() {
        for (var effect : List.of(OrbEffects.orbit(0x85FFE6), OrbEffects.vortex(0xBB99FF), OrbEffects.burst(0xFFAA55))) {
            assertTrue(effect.layers().stream().mapToInt(OrbEffect.Layer::count).sum() <= 192);
            assertTrue(effect.sounds().isEmpty());
            int global = 0;
            for (var layer : effect.layers()) {
                for (int index = 0; index < layer.count(); index++, global++) {
                    var motion = new OrbMotion(effect, layer, index, global, 42, 1);
                    for (int tick = motion.simulated(); tick < effect.timeline().duration(); tick++) {
                        motion.advanceTo(tick);
                        assertTrue(Double.isFinite(motion.position().length()));
                        assertTrue(motion.maxSpeed() <= 1.2 + 1e-12);
                        var appearance = motion.appearance(tick);
                        assertTrue(appearance.alpha() >= 0 && appearance.alpha() <= 1);
                    }
                    assertFalse(motion.alive(effect.timeline().duration()));
                }
            }
        }
    }

    @Test void changingAppearanceDoesNotChangeSeededMotionOrTiming() {
        var original = OrbEffects.orbit(0xAABBCC);
        var layer = original.layers().get(1);
        var styled = layer.toBuilder().style(OrbStyle.SPARK.withSharpness(3.25f).withTrail(TrailStyle.RIBBON.withSharpness(.5f))).build();
        for (int seed : new int[]{0, 123, -521}) {
            var before = new OrbMotion(original, layer, 3, 4, seed, 1.5);
            var after = new OrbMotion(original, styled, 3, 4, seed, 1.5);
            for (int tick = 0; tick <= original.timeline().duration(); tick++) {
                before.advanceTo(tick);
                after.advanceTo(tick);
                assertEquals(before.position(), after.position());
                assertEquals(before.velocity(), after.velocity());
                assertEquals(before.appearance(tick), after.appearance(tick));
                assertEquals(before.alive(tick), after.alive(tick));
            }
        }
    }

    @Test void effectSharpnessCopiesAllEmittersAndPreservesTheDefinition() {
        var original = OrbEffects.orbit(0xAABBCC).toBuilder()
            .trail(new OrbEffect.Trail(OrbEffect.Role.RING, 2, 1, 12, .1f, 0xAABBCC)).build();
        var sharp = original.withSharpness(3);
        assertEquals(original.timeline(), sharp.timeline());
        assertEquals(original.sounds(), sharp.sounds());
        assertEquals(original.initialParticles(1), sharp.initialParticles(1));
        assertEquals(3, sharp.trail().style().sharpness());
        assertEquals(1, original.trail().style().sharpness());
        for (int i = 0; i < original.layers().size(); i++) {
            assertEquals(3, sharp.layers().get(i).style().sharpness());
            assertEquals(original.layers().get(i), sharp.layers().get(i).toBuilder().style(original.layers().get(i).style()).build());
        }
    }

    @Test void legacyConstructorsAndBuildersKeepTheirOriginalDefaults() {
        var layer = new OrbEffect.Layer("gather", OrbEffect.Role.RING, 12, 0xAABBCC, .1f,
            1, .5, .06, .001, .13, .5, .026, .017, 1200);
        assertEquals(layer, OrbEffect.Layer.of(OrbEffect.Role.RING, 12).color(0xAABBCC).build());
        assertEquals(OrbStyle.DEFAULT, layer.style());
        assertEquals(OrbStyle.DEFAULT, new OrbEffect.Trail(OrbEffect.Role.RING, 2, 1, 12, .1f, 0xAABBCC).style());
        assertEquals(100, OrbTimeline.standard().duration());
        assertEquals(List.of("gather", "orbit", "flight", "collapse", "burst"),
            OrbTimeline.standard().phases().stream().map(OrbTimeline.Phase::name).toList());
    }

    @Test void editingPresetsDoesNotMutateTheOriginalOrShareBuilderLists() {
        var original = OrbEffects.orbit(0xAABBCC);
        var changed = original.withColor(0xFF0000);
        assertEquals(original.timeline(), changed.timeline());
        assertTrue(original.layers().stream().allMatch(layer -> layer.color() == 0xAABBCC));
        assertTrue(changed.layers().stream().allMatch(layer -> layer.color() == 0xFF0000));
        assertEquals(original, original.toBuilder().build());
        var builder = original.toBuilder();
        var copy = builder.build();
        builder.layer(OrbEffect.Layer.of(OrbEffect.Role.CORE, 1).build());
        assertEquals(original.layers(), copy.layers());
        assertThrows(UnsupportedOperationException.class, () -> copy.layers().clear());
    }
}
