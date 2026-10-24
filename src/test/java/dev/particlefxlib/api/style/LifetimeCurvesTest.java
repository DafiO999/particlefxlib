package dev.particlefxlib.api.style;

import dev.particlefxlib.api.animation.OrbEffects;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LifetimeCurvesTest {
    @Test void keyframesInterpolateClampAndEaseWithoutOverflow() {
        var curve=FloatCurve.keyframes(FloatCurve.at(0,0),FloatCurve.at(.25f,2),FloatCurve.at(1,1));
        assertEquals(0,curve.sample(-1));assertEquals(1,curve.sample(2));
        assertEquals(1,curve.sample(.125f));assertEquals(1.5f,curve.sample(.625f));
        assertEquals(.15625f,FloatCurve.smooth(0,1).sample(.25f));
        assertEquals(0,FloatCurve.linear(-Float.MAX_VALUE,Float.MAX_VALUE).sample(.5f));
        assertThrows(UnsupportedOperationException.class,()->curve.keyframes().clear());
    }
    @Test void colorsInterpolateEachChannelAndDefensivelyCopyKeys() {
        var keys=new ColorGradient.Keyframe[]{ColorGradient.at(0,0x000000),ColorGradient.at(1,0xFFFFFF)};
        var gradient=ColorGradient.keyframes(keys);keys[0]=ColorGradient.at(0,0xFF0000);
        assertEquals(0,gradient.sample(-1));assertEquals(0x808080,gradient.sample(.5f));assertEquals(0xFFFFFF,gradient.sample(2));
        assertThrows(UnsupportedOperationException.class,()->gradient.keyframes().clear());
    }
    @Test void sizeAndOpacityHaveExplicitRangesAndDefaultsAreIdentity() {
        assertFalse(LifetimeCurves.DEFAULT.enabled());assertEquals(1,LifetimeCurves.DEFAULT.sizeScale(.7f));
        assertEquals(1,LifetimeCurves.DEFAULT.opacityScale(.7f));
        assertThrows(IllegalArgumentException.class,()->LifetimeCurves.DEFAULT.withSize(FloatCurve.linear(0,4.1f)));
        assertThrows(IllegalArgumentException.class,()->LifetimeCurves.DEFAULT.withOpacity(FloatCurve.linear(-.1f,1)));
        assertThrows(IllegalArgumentException.class,()->FloatCurve.linear(Float.NaN,1));
        assertThrows(IllegalArgumentException.class,()->FloatCurve.keyframes(FloatCurve.at(0,0),FloatCurve.at(0,1),FloatCurve.at(1,0)));
        assertThrows(IllegalArgumentException.class,()->ColorGradient.keyframes(ColorGradient.at(.2f,0),ColorGradient.at(1,1)));
    }
    @Test void effectRestylingPreservesCurvesMotionAndLegacyConstructors() {
        var original=OrbEffects.vortex(0xABCDEF);
        var curves=LifetimeCurves.DEFAULT.withSize(FloatCurve.smooth(.5f,2)).withOpacity(FloatCurve.linear(1,0))
            .withColor(ColorGradient.between(0x75E9E3,0xFF85BB));
        var copy=original.withCurves(curves).withColor(0x123456).withBlur(2).withPixelization(Pixelization.MINECRAFT);
        assertEquals(original.timeline(),copy.timeline());assertEquals(original.sounds(),copy.sounds());
        for(int i=0;i<copy.layers().size();i++) {
            var a=original.layers().get(i);var b=copy.layers().get(i);
            assertEquals(LifetimeCurves.DEFAULT,a.curves());assertEquals(curves,b.curves());
            assertEquals(a.radius(),b.radius());assertEquals(a.spin(),b.spin());assertEquals(a.life(),b.life());
            assertEquals(b,b.toBuilder().build());
        }
        if(copy.trail()!=null)assertEquals(curves,copy.trail().curves());
        assertEquals(LifetimeCurves.DEFAULT,original.layers().getFirst().curves());
    }
}
