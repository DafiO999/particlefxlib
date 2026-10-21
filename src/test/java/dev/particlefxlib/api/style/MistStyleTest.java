package dev.particlefxlib.api.style;

import dev.particlefxlib.api.animation.MistCloud;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MistStyleTest {
    @Test void defaultsPreserveTheExistingMistEnvelopes() {
        for(int i=-100;i<=1100;i++) {
            double progress=i/1000.;
            assertEquals(MistCloud.scale(progress),MistStyle.DEFAULT.scale(progress));
            assertEquals(MistCloud.opacity(progress),MistStyle.DEFAULT.opacity(progress));
        }
    }

    @Test void cloudProfilesCanStayConstantGrowOrShrinkWithoutChangingTheDefault() {
        var constant=MistStyle.DEFAULT.withGrowth(1,1);
        var shrinking=MistStyle.DEFAULT.withGrowth(2,.25);
        for(int i=0;i<=100;i++) {
            double progress=i/100.;
            assertEquals(1,constant.scale(progress));
            assertTrue(shrinking.scale(progress)>=.25 && shrinking.scale(progress)<=2);
            if(i>0)assertTrue(shrinking.scale(progress)<=shrinking.scale(progress-.01));
        }
        assertEquals(2,shrinking.scale(0));assertEquals(.25f,shrinking.scale(1));
        assertEquals(.65f,MistStyle.DEFAULT.scale(0));assertEquals(1.75f,MistStyle.DEFAULT.scale(1));
    }

    @Test void fadeDurationsControlArrivalAndDissolveAndCanBeDisabled() {
        var profile=MistStyle.DEFAULT.withFade(.1,.2);
        assertEquals(0,profile.opacity(0));assertEquals(.5f,profile.opacity(.05));
        assertEquals(1,profile.opacity(.1));assertEquals(1,profile.opacity(.8));
        assertEquals(.5f,profile.opacity(.9));assertEquals(0,profile.opacity(1));
        var instant=profile.withFade(0,0);
        assertEquals(1,instant.opacity(0));assertEquals(1,instant.opacity(.999));assertEquals(0,instant.opacity(1));
        assertEquals(0,instant.opacity(-.01));assertEquals(0,instant.opacity(Double.NaN));
    }

    @Test void invalidProfilesFailBeforeParticlesAreCreated() {
        for(double value:new double[]{-.01,3.01,Double.NaN,Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,()->MistStyle.DEFAULT.withGrowth(value,1));
            assertThrows(IllegalArgumentException.class,()->MistStyle.DEFAULT.withGrowth(1,value));
        }
        for(double value:new double[]{-.01,1.01,Double.NaN,Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,()->MistStyle.DEFAULT.withFade(value,.5));
            assertThrows(IllegalArgumentException.class,()->MistStyle.DEFAULT.withFade(.1,value));
        }
    }
}
