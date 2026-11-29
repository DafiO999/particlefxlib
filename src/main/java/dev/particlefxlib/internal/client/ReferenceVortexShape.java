package dev.particlefxlib.internal.client;

import dev.particlefxlib.api.animation.OrbVector;
import dev.particlefxlib.api.style.MagicLineStyle;

/** A rising braid that opens along its axis and draws back together at the tip. */
public final class ReferenceVortexShape {
    public static OrbVector point(MagicLineStyle style, int strand, double progress, double ticks) {
        double u = Math.clamp(progress, 0, 1);
        boolean wisp = strand >= style.strands();
        double phase = (double) strand / (style.strands() + 2);
        double seedPhase = Math.floorMod(style.seed(), 1024) / 1024.0;
        double angle = Math.TAU * (1.4 * u + phase + seedPhase) - ticks * style.speed() * .045;
        double radius = style.amplitude() * (.16 + 1.1 * Math.sin(Math.PI * u));
        double lift = style.amplitude() * .9 * (u - .5);
        double along = style.length() * (u - .5);
        if (wisp) {
            radius *= 1.4;
            along *= .85;
        }
        return new OrbVector(along, lift + radius * Math.sin(angle), .65 * radius * Math.cos(angle));
    }

    public static double width(MagicLineStyle style, int strand, double progress) {
        double lengthwise = Math.sin(Math.PI * Math.clamp(progress, 0, 1));
        double envelope = .12 + .88 * lengthwise * lengthwise;
        double scale = strand >= style.strands() ? .55 : strand < 2 ? 4 : 1.25;
        return style.width() * envelope * scale;
    }

    private ReferenceVortexShape() {}
}
