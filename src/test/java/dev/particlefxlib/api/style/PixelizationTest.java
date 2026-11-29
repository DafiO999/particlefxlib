package dev.particlefxlib.api.style;

import dev.particlefxlib.api.animation.OrbEffects;
import dev.particlefxlib.internal.render.AppearanceData;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PixelizationTest {
    @Test void orbsDefaultToPixelArtWithAnExplicitSmoothOption() {
        assertEquals(1,OrbStyle.DEFAULT.pixelization());assertEquals(1,OrbStyle.MIST.pixelization());
        assertEquals(0,TrailStyle.DEFAULT.pixelization());
        assertEquals(1,TrailStyle.TRACKED.pixelization());
        assertEquals(1,new OrbStyle(OrbStyle.Shape.GLOW,.5f,TrailStyle.NONE,2).pixelization());
        assertEquals(0,OrbStyle.MOTE.withPixelization(Pixelization.SMOOTH).pixelization());
        assertEquals(0,new TrailStyle(5,.3f,.2f,1.6f,2).pixelization());
        assertEquals(0,AppearanceData.pixelizationOffset(0));
    }

    @Test void independentControlsSurviveStyleAndEffectEdits() {
        var style=OrbStyle.MIST.withPixelization(.5f).withSharpness(2).withOpacity(.4f).withTrail(TrailStyle.WISP);
        assertEquals(.5f,style.pixelization());assertEquals(2,style.sharpness());assertEquals(1,OrbStyle.MIST.pixelization());
        assertEquals(2,TrailStyle.RIBBON.withPixelization(2).withSharpness(.5f).pixelization());
        var original=OrbEffects.vortex(0x75E9E3);var pixel=original.withPixelization(1.5f);
        assertEquals(original.timeline(),pixel.timeline());assertEquals(original.sounds(),pixel.sounds());
        for(int i=0;i<pixel.layers().size();i++) {
            var a=original.layers().get(i);var b=pixel.layers().get(i);
            assertEquals(a,b.toBuilder().style(b.style().withPixelization(a.style().pixelization())).build());
            assertEquals(1.5f,b.style().pixelization());
        }
        if(pixel.trail()!=null)assertEquals(1.5f,pixel.trail().style().pixelization());
    }

    @Test void legacyControlsLeaveLocalUvsUnchangedForTheAuthoredGrid() {
        for(float value:new float[]{0,.001f,.13f,.5f,1,2,4}) {
            assertEquals(0,AppearanceData.pixelizationOffset(value));
        }
    }

    @Test void invalidStrengthsFailAndGlobalSettingsAreReversible() {
        for(float value:new float[]{-.01f,4.01f,Float.NaN,Float.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,()->OrbStyle.MIST.withPixelization(value));
            assertThrows(IllegalArgumentException.class,()->TrailStyle.WISP.withPixelization(value));
            assertThrows(IllegalArgumentException.class,()->ParticleAppearance.setPixelization(value));
            assertThrows(IllegalArgumentException.class,()->AppearanceData.pixelizationOffset(value));
        }
        float previous=ParticleAppearance.pixelization();
        try {ParticleAppearance.setPixelization(1);assertEquals(1,ParticleAppearance.pixelization());}
        finally {ParticleAppearance.setPixelization(previous);}
    }
}
