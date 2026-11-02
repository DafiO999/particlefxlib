package dev.particlefxlib.api.style;

import dev.particlefxlib.internal.client.MagicLineShape;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MagicLineStyleTest {
    @Test void namedEditsAreImmutableAndBlurUsesTheMenuScale() {
        var original=MagicLineStyle.DEFAULT;
        var edited=original.withLength(10).withAmplitude(2).withWidth(.1f).withStrands(9)
            .withSpeed(2).withLife(200).withColor(0xAABBFF).withSeed(123).withPixelization(2).withBlur(4);
        assertEquals(8,original.length());assertEquals(1,original.sharpness());assertEquals(0,original.pixelization());
        assertEquals(10,edited.length());assertEquals(.25f,edited.sharpness());assertEquals(123,edited.seed());
        assertEquals(2,edited.withBlur(4).withSharpness(2).sharpness());
        assertEquals(2,edited.withSharpness(2).withBlur(.5f).sharpness());
    }
    @Test void invalidSettingsFailWithUsefulNames() {
        var s=MagicLineStyle.DEFAULT;
        assertTrue(assertThrows(IllegalArgumentException.class,()->s.withLength(Float.NaN)).getMessage().contains("Length"));
        assertThrows(IllegalArgumentException.class,()->s.withLength(17));
        assertThrows(IllegalArgumentException.class,()->s.withAmplitude(-1));
        assertThrows(IllegalArgumentException.class,()->s.withWidth(0));
        assertThrows(IllegalArgumentException.class,()->s.withStrands(10));
        assertThrows(IllegalArgumentException.class,()->s.withSpeed(Float.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class,()->s.withLife(9));
        assertThrows(IllegalArgumentException.class,()->s.withColor(-1));
        assertThrows(IllegalArgumentException.class,()->s.withBlur(0));
        assertThrows(IllegalArgumentException.class,()->s.withPixelization(5));
    }
    @Test void ribbonsAreContinuousDeterministicBoundedAndActuallyCurl() {
        var s=MagicLineStyle.DEFAULT;
        boolean curlsBack=false;
        for(int strand=0;strand<s.strands();strand++)for(int tick=0;tick<s.life();tick+=5) {
            var previous=MagicLineShape.point(s,strand,0,tick);
            for(int i=1;i<=224;i++) {
                var point=MagicLineShape.point(s,strand,i/224.0,tick);
                assertEquals(point,MagicLineShape.point(s,strand,i/224.0,tick));
                assertTrue(point.length()<8,"Curve escaped its local bounds");
                assertTrue(point.subtract(previous).length()<.25,"Spatial curve kink");
                assertTrue(point.subtract(MagicLineShape.point(s,strand,i/224.0,tick+.01)).length()<.003,"Motion discontinuity");
                curlsBack|=point.x()<previous.x();previous=point;
            }
        }
        assertTrue(curlsBack,"Source should curl back on itself");
        assertNotEquals(MagicLineShape.point(s,0,.4,20),MagicLineShape.point(s.withSeed(900),0,.4,20));
        var frozen=s.withSpeed(0);
        assertEquals(MagicLineShape.point(frozen,0,.4,0),MagicLineShape.point(frozen,0,.4,100));
        var flat=s.withAmplitude(0);
        assertEquals(0,MagicLineShape.point(flat,0,.4,100).y());
        assertEquals(0,MagicLineShape.point(flat,0,.4,100).z());
    }
    @Test void fadesAreSmoothAndAppearanceDoesNotChangeMotion() {
        for(int life:new int[]{10,160,1200}) {
            assertEquals(0,MagicLineShape.fade(0,life));assertEquals(0,MagicLineShape.fade(life,life));
            assertEquals(1,MagicLineShape.fade(life/2.0,life));
            for(double t=0;t<=life;t+=.5)assertEquals(MagicLineShape.fade(t,life),MagicLineShape.fade(life-t,life),1e-6);
        }
        var original=MagicLineStyle.DEFAULT;var edited=original.withBlur(4).withPixelization(4).withColor(0xFF7799).withWidth(.2f);
        for(int t=0;t<160;t++)assertEquals(MagicLineShape.point(original,2,.4,t),MagicLineShape.point(edited,2,.4,t));
    }
}
