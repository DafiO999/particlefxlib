package dev.particlefxlib.api.animation;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.particlefxlib.api.client.SoftOrbVolumes;
import dev.particlefxlib.api.style.OrbStyle;
import java.util.IdentityHashMap;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SurfaceReentrancyTest {
    private static final Vec3 EYE=new Vec3(0,2,8);
    @Test void nestedPaintCallbacksCannotChangeTheOuterVertexStream() {
        for(boolean reduced:new boolean[]{false,true}) {
            var reference=new Digest();var nested=new Digest();var actual=new Digest();
            SoftOrbVolumes.paintedHemisphere(reference,EYE,Vec3.ZERO,2,n->0xFF5400,.7f,OrbStyle.GLOW,reduced);
            boolean[] first={true};
            SoftOrbVolumes.paintedHemisphere(actual,EYE,Vec3.ZERO,2,n->{
                if(first[0]) {
                    first[0]=false;
                    SoftOrbVolumes.paintedHemisphere(nested,EYE,Vec3.ZERO,2,p->0x0099FF,.7f,OrbStyle.GLOW,reduced);
                }
                return 0xFF5400;
            },.7f,OrbStyle.GLOW,reduced);
            assertTrue(actual.vertices>0 && nested.vertices==actual.vertices);
            assertEquals(reference.vertices,actual.vertices);assertEquals(reference.hash,actual.hash);
            assertNotEquals(reference.hash,nested.hash);
        }
    }
    @Test void argbColorsAreCachedOncePerLatticeVertexAndCallbackFailureReleasesScratch() {
        var calls=new IdentityHashMap<Vec3,Integer>();var baseline=new Digest();var actual=new Digest();
        SoftOrbVolumes.paintedHemisphere(baseline,EYE,Vec3.ZERO,2,n->0xFFFFFF,1,OrbStyle.GLOW,true);
        SoftOrbVolumes.paintedHemisphere(actual,EYE,Vec3.ZERO,2,n->{calls.merge(n,1,Integer::sum);return 0xFFFFFFFF;},1,OrbStyle.GLOW,true);
        assertEquals(baseline.hash,actual.hash);assertTrue(calls.values().stream().allMatch(count->count==1));
        assertThrows(IllegalStateException.class,()->SoftOrbVolumes.paintedHemisphere(new Digest(),EYE,Vec3.ZERO,2,n->{throw new IllegalStateException();},1,OrbStyle.GLOW,true));
        var after=new Digest();SoftOrbVolumes.paintedHemisphere(after,EYE,Vec3.ZERO,2,n->0xFFFFFF,1,OrbStyle.GLOW,true);
        assertEquals(baseline.hash,after.hash);
    }
    private static final class Digest implements VertexConsumer {
        long hash=1;int vertices;
        void add(int value) {hash=(hash^value)*0x100000001b3L;}
        public VertexConsumer addVertex(float x,float y,float z) {vertices++;add(Float.floatToRawIntBits(x));add(Float.floatToRawIntBits(y));add(Float.floatToRawIntBits(z));return this;}
        public VertexConsumer setColor(int r,int g,int b,int a) {add(r);add(g);add(b);add(a);return this;}
        public VertexConsumer setUv(float u,float v) {add(Float.floatToRawIntBits(u));add(Float.floatToRawIntBits(v));return this;}
        public VertexConsumer setUv1(int u,int v) {add(u);add(v);return this;}
        public VertexConsumer setUv2(int u,int v) {add(u);add(v);return this;}
        public VertexConsumer setNormal(float x,float y,float z) {add(Float.floatToRawIntBits(x));add(Float.floatToRawIntBits(y));add(Float.floatToRawIntBits(z));return this;}
    }
}
