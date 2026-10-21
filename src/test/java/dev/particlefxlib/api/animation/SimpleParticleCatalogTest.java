package dev.particlefxlib.api.animation;

import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.examples.SimpleParticleCatalog;
import dev.particlefxlib.examples.SimpleParticleCatalog.Variant;
import dev.particlefxlib.examples.ShowcaseCatalog;
import dev.particlefxlib.examples.ShowcaseCatalog.Mode;
import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SimpleParticleCatalogTest {
    @Test void nineSimplePresetsCoverEveryMaterialAndThreeDistinctSizeColorRows() {
        assertEquals(9,Variant.values().length);assertEquals(3,SimpleParticleCatalog.ROWS);
        var names=new HashSet<String>();var shapes=new HashSet<OrbStyle.Shape>();var colors=new HashSet<Integer>();
        for(var variant:Variant.values()) {
            assertTrue(names.add(variant.id));assertFalse(variant.description.isBlank());
            var original=SimpleParticleCatalog.style(variant,Mode.NORMAL);shapes.add(original.shape());
            for(var mode:Mode.values()) {
                var style=SimpleParticleCatalog.style(variant,mode);
                assertEquals(mode.sharpness,style.sharpness());
                assertEquals(original,style.withSharpness(1));
            }
        }
        assertEquals(java.util.Set.of(OrbStyle.Shape.values()),shapes);
        for(int row=0;row<3;row++) {
            assertTrue(colors.add(SimpleParticleCatalog.color(row)));
            if(row>0)assertTrue(SimpleParticleCatalog.size(row)>SimpleParticleCatalog.size(row-1));
        }
    }

    @Test void simpleCellsStaySeparatedAndUseTheSameMotionForEverySizeRow() {
        for(var variant:Variant.values())for(int tick=0;tick<=ShowcaseCatalog.DURATION;tick+=2)for(int row=0;row<3;row++) {
            var frame=SimpleParticleCatalog.sample(variant,row,tick);
            assertEquals(frame,SimpleParticleCatalog.sample(variant,row,tick));
            assertTrue(Math.abs(frame.position().x())+frame.size()<SimpleParticleCatalog.COLUMN_GAP/2);
            assertTrue(Math.abs(frame.position().y()-(1-row)*SimpleParticleCatalog.ROW_GAP)+frame.size()<SimpleParticleCatalog.ROW_GAP/2);
            var top=SimpleParticleCatalog.sample(variant,0,tick);
            assertEquals(top.position().x(),frame.position().x());assertEquals(top.position().z(),frame.position().z());
            assertEquals(top.position().y()-row*SimpleParticleCatalog.ROW_GAP,frame.position().y(),1e-12);
            assertEquals(ShowcaseCatalog.envelope(tick),frame.opacity());
        }
    }

    @Test void wispAndRibbonShareMotionAndMistKeepsTheAuthoredSize() {
        for(int tick=0;tick<=160;tick+=4)for(int row=0;row<3;row++) {
            assertEquals(SimpleParticleCatalog.sample(Variant.WISP,row,tick),SimpleParticleCatalog.sample(Variant.RIBBON,row,tick));
            assertEquals(SimpleParticleCatalog.size(row),SimpleParticleCatalog.sample(Variant.MIST,row,tick).size());
        }
    }

    @Test void invalidSampleInputsFailBeforePlayback() {
        assertThrows(IllegalArgumentException.class,()->SimpleParticleCatalog.sample(Variant.GLOW,3,0));
        assertThrows(IllegalArgumentException.class,()->SimpleParticleCatalog.sample(Variant.GLOW,0,Double.NaN));
        assertThrows(IllegalArgumentException.class,()->SimpleParticleCatalog.color(-1));
        assertThrows(NullPointerException.class,()->SimpleParticleCatalog.style(null,Mode.NORMAL));
    }
}
