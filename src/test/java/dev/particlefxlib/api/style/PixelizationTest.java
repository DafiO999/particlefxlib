package dev.particlefxlib.api.style;

import dev.particlefxlib.api.animation.OrbEffects;
import dev.particlefxlib.internal.render.AppearanceData;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PixelizationTest {
    @Test void legacyConstructorsAndDefaultsRemainSmooth() {
        assertEquals(0,OrbStyle.DEFAULT.pixelization());assertEquals(0,OrbStyle.MIST.pixelization());
        assertEquals(0,TrailStyle.DEFAULT.pixelization());
        assertEquals(0,new OrbStyle(OrbStyle.Shape.GLOW,.5f,TrailStyle.NONE,2).pixelization());
        assertEquals(0,new TrailStyle(5,.3f,.2f,1.6f,2).pixelization());
        assertEquals(0,AppearanceData.pixelizationOffset(0));
    }

    @Test void independentControlsSurviveStyleAndEffectEdits() {
        var style=OrbStyle.MIST.withPixelization(1).withSharpness(2).withOpacity(.4f).withTrail(TrailStyle.WISP);
        assertEquals(1,style.pixelization());assertEquals(2,style.sharpness());assertEquals(0,OrbStyle.MIST.pixelization());
        assertEquals(2,TrailStyle.RIBBON.withPixelization(2).withSharpness(.5f).pixelization());
        var original=OrbEffects.vortex(0x75E9E3);var pixel=original.withPixelization(1.5f);
        assertEquals(original.timeline(),pixel.timeline());assertEquals(original.sounds(),pixel.sounds());
        for(int i=0;i<pixel.layers().size();i++) {
            var a=original.layers().get(i);var b=pixel.layers().get(i);
            assertEquals(a,b.toBuilder().style(b.style().withPixelization(0)).build());
            assertEquals(1.5f,b.style().pixelization());
        }
        if(pixel.trail()!=null)assertEquals(1.5f,pixel.trail().style().pixelization());
    }

    @Test void encodedGridPreservesLocalUvsAndDoesNotConsumeSeedOrSharpnessBits() {
        for(float value:new float[]{0,.001f,.13f,.5f,1,2,4}) {
            float offset=AppearanceData.pixelizationOffset(value);
            for(float uv:new float[]{0,.03f,.5f,1}) {
                float encoded=offset+uv,code=(float)Math.floor(encoded*.5);
                assertEquals(offset*.5,code);
                assertEquals(uv,encoded-code*2,1e-4);
            }
            assertTrue(offset>=0 && offset<=512);
            if(value>0)assertTrue(offset>0);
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
