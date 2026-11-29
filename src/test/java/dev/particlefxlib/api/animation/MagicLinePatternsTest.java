package dev.particlefxlib.api.animation;

import dev.particlefxlib.api.style.MagicLineStyle;
import dev.particlefxlib.internal.client.MagicLineShape;
import dev.particlefxlib.internal.client.ReferenceVortexShape;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MagicLinePatternsTest {
    @Test void newPatternsHaveBoundedContinuousDeterministicPathsAndSeamlessPetals() {
        var style=MagicLineStyle.DEFAULT;
        assertEquals(5,MagicLinePattern.values().length);
        for(var pattern:MagicLinePattern.values()) {
            int paths=MagicLineShape.paths(pattern,style);
            assertTrue(paths>0 && paths<=15);
            for(int path=0;path<paths;path++)for(int tick:new int[]{0,37,92,159}) {
                var previous=MagicLineShape.point(pattern,style,path,0,tick);
                for(int i=1;i<=256;i++) {
                    double u=i/256.0;
                    var p=MagicLineShape.point(pattern,style,path,u,tick);
                    assertEquals(p,MagicLineShape.point(pattern,style,path,u,tick));
                    assertTrue(p.length()<9,"Escaped bounds: "+pattern);
                    assertTrue(p.subtract(previous).length()<.35,"Spatial kink: "+pattern);
                    assertTrue(p.subtract(MagicLineShape.point(pattern,style,path,u,tick+.001)).length()<.001,"Temporal kink: "+pattern);
                    previous=p;
                }
                if(MagicLineShape.closed(pattern,style,path)) {
                    var start=MagicLineShape.point(pattern,style,path,0,tick);
                    var end=MagicLineShape.point(pattern,style,path,1,tick);
                    assertTrue(start.subtract(end).length()<1e-9,"Petal closure seam");
                }
            }
        }
    }
    @Test void vortexWidensIntoARisingBraidAndRotatesAroundItsAxis() {
        var style = MagicLineStyle.DEFAULT;
        var pattern = MagicLinePattern.REFERENCE_VORTEX;
        assertEquals(style.strands() + 2, MagicLineShape.paths(pattern, style));
        var start = MagicLineShape.point(pattern, style, 0, 0, 0);
        var tip = MagicLineShape.point(pattern, style, 0, 1, 0);
        var middle = MagicLineShape.point(pattern, style, 0, .5, 0);
        var rotated = MagicLineShape.point(pattern, style, 0, .5, 20);
        assertEquals(style.length(), tip.x() - start.x(), 1e-8);
        assertTrue(tip.y() > start.y());
        assertEquals(middle.x(), rotated.x(), 1e-8);
        assertTrue(middle.subtract(rotated).length() > .5);
        assertTrue(ReferenceVortexShape.width(style, 0, .5) > ReferenceVortexShape.width(style, 0, .1) * 4);
        assertTrue(ReferenceVortexShape.width(style, 0, .5) > ReferenceVortexShape.width(style, style.strands(), .5));
    }
    @Test void flowerHasFiveRoundedPetalsAndFlowLeavesIt() {
        var style=MagicLineStyle.DEFAULT;
        int path=style.strands(),count=1000,peaks=0;
        double[] radius=new double[count];
        for(int i=0;i<count;i++) {
            var p=MagicLineShape.point(MagicLinePattern.FLOWER_FLOW,style,path,i/(double)count,0);
            radius[i]=Math.hypot(p.x()+style.length()*.28,p.y());
        }
        for(int i=0;i<count;i++)if(radius[i]>radius[(i+count-1)%count] && radius[i]>radius[(i+1)%count])peaks++;
        assertEquals(5,peaks);
        var start=MagicLineShape.point(MagicLinePattern.FLOWER_FLOW,style,0,0,30);
        var end=MagicLineShape.point(MagicLinePattern.FLOWER_FLOW,style,0,1,30);
        assertTrue(end.x()-start.x()>6,"Flow must leave the flower toward the right");
    }
    @Test void ringGapsAndPlanesActuallyRotateWhileRadiusStaysStable() {
        var style=MagicLineStyle.DEFAULT;
        for(int ring=0;ring<3;ring++) {
            var head=MagicLineShape.point(MagicLinePattern.SPINNING_RINGS,style,ring,0,0);
            var moved=MagicLineShape.point(MagicLinePattern.SPINNING_RINGS,style,ring,0,20);
            assertTrue(head.subtract(moved).length()>.5,"Ring must visibly rotate");
            assertEquals(head.length(),moved.length(),1e-9);
            var tail=MagicLineShape.point(MagicLinePattern.SPINNING_RINGS,style,ring,1,20);
            assertTrue(tail.subtract(moved).length()>1,"Rotating gap must remain open");
        }
    }
    @Test void legacyGeometryIsUnchangedAndSpeedZeroFreezesEveryNewPattern() {
        var style=MagicLineStyle.DEFAULT;
        for(int tick=0;tick<160;tick++)assertEquals(MagicLineShape.point(style,2,.4,tick),
            MagicLineShape.point(MagicLinePattern.WAVY,style,2,.4,tick));
        for(var pattern:MagicLinePattern.values())for(int path=0;path<MagicLineShape.paths(pattern,style);path++) {
            var frozen=style.withSpeed(0);
            assertEquals(MagicLineShape.point(pattern,frozen,path,.4,0),MagicLineShape.point(pattern,frozen,path,.4,100));
            assertEquals(MagicLineShape.point(pattern,style,path,.4,20),
                MagicLineShape.point(pattern,style.withBlur(4).withPixelization(4).withColor(0xFFCCFF),path,.4,20));
        }
    }
}
