package dev.particlefxlib.examples;

import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/** A client-only parametric animation using the supported particle subclass hook and native wakes. */
public final class AuroraHelix implements AutoCloseable {
    private final List<SoftOrbParticle> particles = new ArrayList<>();
    private static final OrbStyle STYLE = OrbStyle.GLOW.withTrail(new TrailStyle(16,.7f,.35f,1.4f));

    /** Keep this handle to cancel only this animation. The particles also expire after 150 ticks. */
    public static AuroraHelix spawn(Vec3 center) {
        var handle = new AuroraHelix();
        var mc = Minecraft.getInstance();
        if (mc.level==null || mc.player==null || SoftOrbParticle.sprites()==null
            || mc.options.particles().get()==ParticleStatus.MINIMAL
            || mc.player.position().distanceToSqr(center)>32*32) return handle;
        int stride = mc.options.particles().get()==ParticleStatus.DECREASED ? 2 : 1;
        for (int strand=0;strand<3;strand++) for (int i=0;i<32;i+=stride) {
            var orb = new HelixOrb(mc.level,center,strand,i,false);
            handle.particles.add(orb);mc.particleEngine.add(orb);
        }
        for (int band=0;band<2;band++) for (int i=0;i<16;i+=stride) {
            var orb = new HelixOrb(mc.level,center,band,i,true);
            handle.particles.add(orb);mc.particleEngine.add(orb);
        }
        return handle;
    }

    public int liveParticles() { return (int)particles.stream().filter(SoftOrbParticle::isAlive).count(); }
    @Override public void close() { particles.forEach(SoftOrbParticle::remove);particles.clear(); }

    private static final class HelixOrb extends SoftOrbParticle {
        private final Vec3 center;
        private final int strand,index;
        private final boolean band;
        HelixOrb(ClientLevel level,Vec3 center,int strand,int index,boolean band) {
            super(level,center.x,center.y,center.z,0,0,0,sprites());
            this.center=center;this.strand=strand;this.index=index;this.band=band;
            lifetime=150;quadSize=band ? .08f : .14f;
            style(band ? OrbStyle.SPARK.withTrail(TrailStyle.WISP) : STYLE);
            int[] start={0x52FFE1,0xAA85FF,0xFF92CB},end={0xC4FFFA,0xF0ADFF,0xFFD59A};
            int rgb=band ? 0xFFE2A3 : blend(start[strand],end[strand],index/31f);
            setColor((rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f);
            position();xo=x;yo=y;zo=z;
        }
        private void position() {
            double u=index/(band ? 16.0 : 31.0);
            double angle=band ? u*Math.TAU+age*.032 : u*Math.TAU*1.35+strand*Math.TAU/3+age*.045;
            double radius=band ? 2.05 : 1.35+.35*Math.sin(u*Math.PI);
            double height=band ? (strand==0 ? -3 : 3) : (u-.5)*5.8;
            setPos(center.x+Math.cos(angle)*radius,center.y+height,center.z+Math.sin(angle)*radius);
        }
        @Override public void tick() {
            super.tick();position();
        }
    }
    private static int blend(int from,int to,float t) {
        int rgb=0;
        for(int shift:new int[]{16,8,0})rgb|=Math.round((from>>shift&255)*(1-t)+(to>>shift&255)*t)<<shift;
        return rgb;
    }
    private AuroraHelix() {}
}
