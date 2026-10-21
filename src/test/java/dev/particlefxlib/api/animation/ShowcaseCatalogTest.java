package dev.particlefxlib.api.animation;

import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.examples.ShowcaseCatalog;
import dev.particlefxlib.examples.ShowcaseCatalog.Mode;
import dev.particlefxlib.examples.ShowcaseCatalog.Variant;
import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ShowcaseCatalogTest {
    @Test void catalogHasTwelveDistinctThemesAndThirtySixEqualMotionLooks() {
        assertEquals(12,Variant.values().length);
        assertEquals(3,Mode.values().length);
        var names=new HashSet<String>();var materials=new HashSet<OrbStyle.Shape>();
        for(var variant:Variant.values()) {
            assertTrue(names.add(variant.id));assertFalse(variant.description.isBlank());
            assertTrue(variant.count*3<=192);
            assertTrue(variant.count<=ShowcaseCatalog.MAX_PARTICLES);
            for(int i=0;i<variant.count;i++) {
                var original=ShowcaseCatalog.style(variant,i,Mode.NORMAL);
                materials.add(original.shape());
                for(var mode:Mode.values()) {
                    var style=ShowcaseCatalog.style(variant,i,mode);
                    assertEquals(mode.sharpness,style.sharpness());
                    assertEquals(original,style.withSharpness(1),"Only sharpness may differ in a comparison");
                }
            }
        }
        assertEquals(java.util.Set.of(OrbStyle.Shape.values()),materials);
    }

    @Test void allMotionIsDeterministicBoundedAndFadesAtBothEnds() {
        for(var variant:Variant.values())for(int seed:new int[]{0,43789,-123})for(int i=0;i<variant.count;i++) {
            assertEquals(0,ShowcaseCatalog.sample(variant,i,0,seed).opacity());
            assertEquals(0,ShowcaseCatalog.sample(variant,i,ShowcaseCatalog.DURATION,seed).opacity());
            for(int tick=0;tick<=ShowcaseCatalog.DURATION;tick+=4) {
                var frame=ShowcaseCatalog.sample(variant,i,tick,seed);
                assertEquals(frame,ShowcaseCatalog.sample(variant,i,tick,seed));
                assertTrue(frame.position().length()<4);
                assertTrue(frame.opacity()>=0 && frame.opacity()<=1);
                assertTrue(frame.size()>0 && frame.size()<=3);
            }
        }
    }

    @Test void finiteTourCoversEachThemeOnceWithAGapBetweenShows() {
        assertEquals(-1,ShowcaseCatalog.tourIndex(-1));
        for(int index=0;index<12;index++) {
            assertEquals(index,ShowcaseCatalog.tourIndex(index*ShowcaseCatalog.SLOT));
            assertEquals(index,ShowcaseCatalog.tourIndex((index+1)*ShowcaseCatalog.SLOT-1));
        }
        assertTrue(ShowcaseCatalog.SLOT>ShowcaseCatalog.DURATION);
        assertEquals(-1,ShowcaseCatalog.tourIndex(12*ShowcaseCatalog.SLOT));
    }

    @Test void invalidSamplesFailBeforeReachingTheRenderer() {
        assertThrows(IllegalArgumentException.class,()->ShowcaseCatalog.sample(Variant.NEBULA,-1,1,0));
        assertThrows(IllegalArgumentException.class,()->ShowcaseCatalog.sample(Variant.NEBULA,24,1,0));
        assertThrows(IllegalArgumentException.class,()->ShowcaseCatalog.sample(Variant.NEBULA,0,Double.NaN,0));
    }

    @Test void standardComparisonLeavesRoomForEveryThemesParticleFootprint() {
        for(var variant:Variant.values())for(int i=0;i<variant.count;i++)for(int tick=0;tick<=ShowcaseCatalog.DURATION;tick+=4) {
            var frame=ShowcaseCatalog.sample(variant,i,tick,ShowcaseCatalog.SEED);
            double radius=frame.size();
            if(ShowcaseCatalog.style(variant,i,Mode.NORMAL).shape()==OrbStyle.Shape.MIST)
                radius*=MistCloud.scale(tick/(double)ShowcaseCatalog.DURATION);
            assertTrue(Math.abs(frame.position().x())+radius<ShowcaseCatalog.COMPARISON_SPACING/2,
                () -> "Comparison columns overlap for "+variant.id);
        }
    }
}
