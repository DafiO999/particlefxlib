package dev.particlefxlib.api.style;

import dev.particlefxlib.api.animation.OrbEffects;
import dev.particlefxlib.examples.ShowcaseAppearance;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AppearanceApiTest {
    @Test void ownerProfilesStayIndependentAndUpdateLiveWithoutChangingSharedStyles(){
        var alice=java.util.UUID.randomUUID();var bob=java.util.UUID.randomUUID();var original=OrbStyle.GLOW;
        ParticleAppearance.clearOwners();
        try{
            ParticleAppearance.setOwner(alice,new ParticleAppearance.Profile(4,3));ParticleAppearance.setOwner(bob,new ParticleAppearance.Profile(.25f,0));
            try(var a=ParticleAppearance.forOwner(alice)){
                assertEquals(.25f,ParticleAppearance.localSharpness(1));assertEquals(3,ParticleAppearance.localPixelization(0));
                try(var b=ParticleAppearance.forOwner(bob)){assertEquals(4,ParticleAppearance.localSharpness(1));assertEquals(0,ParticleAppearance.localPixelization(0));}
                assertEquals(alice,ParticleAppearance.owner());ParticleAppearance.setOwner(alice,new ParticleAppearance.Profile(2,1));assertEquals(.5f,ParticleAppearance.localSharpness(1));
            }
            assertNull(ParticleAppearance.owner());assertEquals(1,ParticleAppearance.localSharpness(1));assertEquals(0,ParticleAppearance.localPixelization(0));assertEquals(original,OrbStyle.GLOW);
        }finally{ParticleAppearance.clearOwners();}
    }
    @Test void blurAndSharpnessDescribeExactlyTheSameMaterialsAndEffects() {
        var original=OrbEffects.vortex(0x75E9E3);
        for(float blur:new float[]{.25f,.5f,.7f,1,2,4}) {
            assertEquals(OrbStyle.MIST.withSharpness(1/blur),OrbStyle.MIST.withBlur(blur));
            assertEquals(TrailStyle.RIBBON.withSharpness(1/blur),TrailStyle.RIBBON.withBlur(blur));
            assertEquals(original.withSharpness(1/blur),original.withBlur(blur));
            var look=ShowcaseAppearance.DEFAULT.withBlur(blur).withPixelization(Pixelization.MINECRAFT);
            assertEquals(OrbStyle.GLOW.withSharpness(1/blur).withPixelization(1),look.apply(OrbStyle.GLOW));
        }
        assertEquals(1,OrbStyle.MIST.blur());
        assertEquals(.25f,TrailStyle.RIBBON.withSharpness(4).blur());
        assertEquals(1,ShowcaseAppearance.DEFAULT.blur());
        assertEquals(1,ShowcaseAppearance.DEFAULT.pixelization());
    }

    @Test void namedValuesAndFluentEditsStayIndependentAndTheLastBlurOrSharpnessWins() {
        float[] values={Pixelization.SMOOTH,Pixelization.FINE,Pixelization.MINECRAFT,Pixelization.COARSE,Pixelization.VERY_COARSE};
        assertArrayEquals(new float[]{0,.5f,1,2,4},values);
        for(float pixel:values) {
            var style=OrbStyle.MIST.withPixelization(pixel).withBlur(2).withOpacity(.4f);
            assertEquals(pixel,style.pixelization());assertEquals(.5f,style.sharpness());
            assertEquals(2,style.blur());
            assertEquals(3,style.withSharpness(3).sharpness());
            assertEquals(.25f,style.withSharpness(3).withBlur(4).sharpness());
            assertEquals(pixel,TrailStyle.RIBBON.withPixelization(pixel).withBlur(2).pixelization());
        }
        assertEquals(1,OrbStyle.MIST.pixelization());
    }

    @Test void globalBlurUsesTheSameControlAndKeepsPixelizationUntouched() {
        float previous=ParticleAppearance.sharpness(),pixel=ParticleAppearance.pixelization();
        try {
            ParticleAppearance.setPixelization(Pixelization.COARSE);
            ParticleAppearance.setBlur(2);
            assertEquals(.5f,ParticleAppearance.sharpness());assertEquals(2,ParticleAppearance.blur());
            ParticleAppearance.setSharpness(4);
            assertEquals(.25f,ParticleAppearance.blur());assertEquals(Pixelization.COARSE,ParticleAppearance.pixelization());
        } finally {ParticleAppearance.setSharpness(previous);ParticleAppearance.setPixelization(pixel);}
    }

    @Test void invalidBlurReportsTheControlAndItsRange() {
        for(float blur:new float[]{0,-1,.249f,4.01f,Float.NaN,Float.POSITIVE_INFINITY}) {
            var error=assertThrows(IllegalArgumentException.class,()->OrbStyle.MIST.withBlur(blur));
            assertTrue(error.getMessage().contains("Blur") && error.getMessage().contains("0.25") && error.getMessage().contains("4"));
            assertThrows(IllegalArgumentException.class,()->TrailStyle.WISP.withBlur(blur));
            assertThrows(IllegalArgumentException.class,()->OrbEffects.vortex(0x75E9E3).withBlur(blur));
            assertThrows(IllegalArgumentException.class,()->ShowcaseAppearance.DEFAULT.withBlur(blur));
            assertThrows(IllegalArgumentException.class,()->ParticleAppearance.setBlur(blur));
        }
    }
}
