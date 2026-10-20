package dev.particlefxlib.api.animation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Reference positions captured before restructuring the original fixed-step solver. */
class LegacyMotionTest {
    @Test void originalRolesKeepTheirSeededRoutesAndVelocities() {
        double[][] expected = {
            {-.926814791027495, 1.8676710318086707, .8846862782251598, -.7335935559156574, -.2128126638175319, -.10080599865040987},
            {-.926814791027495, 1.8676710318086707, .8846862782251598, -.7335935559156574, -.2128126638175319, -.10080599865040987},
            {.11761511147252318, 1.6365730431411347, .9090312086622705, -.7492904451170802, -.2969537435044022, -.015457374817837585},
            {.1889320377014826, 1.634050669620763, .897373770931331, -.7320535904412906, -.3054790691516527, -.010376662142295677},
            {-1.4943068679350788, 1.8295767090212034, .8666379585703521, -.9462235236977906, -.41645679158588567, -.19726800426256896},
            {-4.555670650575901, 4.343400609505272, -.8211554098394462, -.05733903325787482, .035105472703267124, -.011132937077197997},
            {-3.4724841198704355, -2.9127919645664386, 5.33182992704156, -.029285259099588484, -.02838970831054732, .051967012485454836}
        };
        for (var role : OrbEffect.Role.values()) {
            var layer = OrbEffect.Layer.of(role, 6).build();
            var effect = OrbEffect.builder().layer(layer).build();
            var motion = new OrbMotion(effect, layer, 2, 5, 123, 1);
            motion.advanceTo(52);
            var p = motion.position();
            var v = motion.velocity();
            double[] actual = {p.x(), p.y(), p.z(), v.x(), v.y(), v.z()};
            for (int axis = 0; axis < actual.length; axis++) {
                assertEquals(expected[role.ordinal()][axis], actual[axis], 1e-10, role + " component " + axis);
            }
        }
    }
}
