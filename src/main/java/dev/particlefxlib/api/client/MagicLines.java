package dev.particlefxlib.api.client;

import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.style.MagicLineStyle;
import dev.particlefxlib.api.animation.MagicLinePattern;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import dev.particlefxlib.internal.client.MagicLineShape;
import dev.particlefxlib.internal.client.MagicLineRenderer;
import dev.particlefxlib.internal.client.ReferenceVortexRenderer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Experimental, continuous anime-style magic ribbons with curls, halos and sparse sparks.
 * Call spawn/handle methods on the client thread. At most four effects run concurrently;
 * Minimal, unavailable resources or centers beyond 32 blocks return an inactive handle.
 * Terrain occludes ribbons. Handles expire automatically and are scoped to their original world.
 */
@EventBusSubscriber(modid=ParticleFXLib.ID,value=Dist.CLIENT)
public final class MagicLines implements AutoCloseable {
    private static final Set<MagicLines> ACTIVE=new LinkedHashSet<>();
    private final MagicLineStyle style;
    private final MagicLinePattern pattern;
    private final ClientLevel level;
    private final Vec3 center,axis,up,depth;
    private final List<SoftOrbParticle> sparks=new ArrayList<>();
    private boolean playing;
    private int age;

    /** Reusable builder with {@link MagicLineStyle#DEFAULT}; edits never change existing effects. */
    public static Builder builder() {return new Builder();}
    /** Default cyan ribbons centered in world space. Returns an owned, possibly inactive handle. */
    public static MagicLines spawn(Vec3 center) {return builder().spawn(center);}
    /** Immutable settings captured at spawn time. */
    public MagicLineStyle style() {return style;}
    /** Immutable geometry preset captured at spawn; default {@link MagicLinePattern#WAVY}. */
    public MagicLinePattern pattern() {return pattern;}
    /** True until cancellation, expiry, world change, Minimal, or leaving the 32-block range. */
    public boolean isPlaying() {return playing;}
    /** Immediately removes only this effect's ribbons and sparks; safe to repeat. */
    @Override public void close() {playing=false;ACTIVE.remove(this);sparks.forEach(SoftOrbParticle::remove);sparks.clear();}

    private MagicLines(Vec3 center,Vec3 direction,MagicLineStyle style,MagicLinePattern pattern) {
        var mc=Minecraft.getInstance();
        if(!mc.isSameThread())throw new IllegalStateException("Magic lines must spawn on the client thread");
        this.center=Objects.requireNonNull(center,"center");this.style=style;this.pattern=pattern;level=mc.level;
        if(!Double.isFinite(center.x) || !Double.isFinite(center.y) || !Double.isFinite(center.z))
            throw new IllegalArgumentException("Center must have finite coordinates");
        if(direction==null) {
            var look=mc.player==null ? new Vec3(0,0,-1) : mc.player.getLookAngle();
            var right=new Vec3(-look.z,0,look.x);
            direction=right.lengthSqr()<1e-8 ? new Vec3(1,0,0) : right;
        }
        axis=direction.normalize();
        var vertical=Math.abs(axis.y)>.98 ? new Vec3(0,0,1) : new Vec3(0,1,0);
        up=vertical.subtract(axis.scale(vertical.dot(axis))).normalize();depth=axis.cross(up).normalize();
        if(level==null || mc.player==null || !SoftOrbParticle.ready() || ACTIVE.size()>=4
            || mc.options.particles().get()==ParticleStatus.MINIMAL || mc.player.position().distanceToSqr(center)>32*32)return;
        playing=true;ACTIVE.add(this);
    }

    private Vec3 point(int strand,double u,double ticks) {
        var local=MagicLineShape.point(pattern,style,strand,u,ticks);
        return center.add(axis.scale(local.x())).add(up.scale(local.y())).add(depth.scale(local.z()));
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();
        for(var effect:List.copyOf(ACTIVE)) {
            if(mc.level!=effect.level || mc.player==null || mc.options.particles().get()==ParticleStatus.MINIMAL
                || mc.player.position().distanceToSqr(effect.center)>32*32) {effect.close();continue;}
            if(mc.isPaused())continue;
            if(++effect.age>=effect.style.life()) {effect.close();continue;}
            effect.sparks.removeIf(p -> !p.isAlive());
            int cadence=effect.pattern==MagicLinePattern.REFERENCE_VORTEX
                ? mc.options.particles().get()==ParticleStatus.DECREASED ? 3 : 1 : 3;
            if(effect.style.speed()>0 && effect.age%cadence==0)effect.spark(mc.options.particles().get()==ParticleStatus.DECREASED);
        }
    }
    private void spark(boolean reduced) {
        boolean reference=pattern==MagicLinePattern.REFERENCE_VORTEX;
        int index=reference ? age : age/3;
        boolean tip=reference && index%4==0;
        double u=tip ? .98 : (index*.61803398875)%1;
        double drift=index*2.39996323;
        int path=tip ? 0 : index%MagicLineShape.paths(pattern,style);
        var position=point(path,u,age).add(up.scale(Math.sin(drift)*(tip ? .05 : reference ? .75 : .45)))
            .add(axis.scale(Math.cos(drift)*(tip ? .05 : .18)));
        var material=!tip && index%3==0 ? OrbStyle.SPARK : OrbStyle.GLOW;
        var spark=Particles.orb(material.withTrail(TrailStyle.NONE)).color(tip ? 0xBEFFFF : style.color())
            .size(reduced ? .08f : tip ? .27f : reference ? index%3==0 ? .19f : .13f : index%3==0 ? .15f : .095f)
            .life(tip ? 16 : reference ? 28 : 22)
            .opacity(.85f*MagicLineShape.fade(age,style.life())).blur(1/style.sharpness()).pixelization(style.pixelization())
            .velocity(up.scale(.018).add(depth.scale(Math.sin(drift)*.012))).spawn(position);
        if(spark!=null)sparks.add(spark);
    }
    @SubscribeEvent public static void render(ParticleRenderEvent event) {
        if(ACTIVE.isEmpty())return;
        var mc=Minecraft.getInstance();
        if(mc.options.particles().get()==ParticleStatus.MINIMAL)return;
        var vertices=SoftOrbParticle.RENDER_TYPE.begin(com.mojang.blaze3d.vertex.Tesselator.getInstance(),mc.getTextureManager());
        for(var effect:ACTIVE) {
            if(mc.level!=effect.level || event.camera().getPosition().distanceToSqr(effect.center)>40*40)continue;
            double time=effect.age+event.partialTick();
            int stride=mc.options.particles().get()==ParticleStatus.DECREASED ? 2 : 1;
            int paths=MagicLineShape.paths(effect.pattern,effect.style);
            for(int strand=0;strand<paths;strand+=stride) {
                boolean closed=MagicLineShape.closed(effect.pattern,effect.style,strand);
                int count=closed ? stride==1 ? 224 : 144 : stride==1 ? 144 : 88;
                if(effect.pattern==MagicLinePattern.WAVY)count=stride==1 ? 112 : 72;
                if(effect.pattern==MagicLinePattern.REFERENCE_VORTEX)count=stride==1 ? 224 : 144;
                var points=new Vec3[count+1];
                for(int i=0;i<=count;i++)points[i]=effect.point(strand,i/(double)count,time);
                if(effect.pattern==MagicLinePattern.REFERENCE_VORTEX)
                    ReferenceVortexRenderer.draw(vertices,event.camera().getPosition(),points,effect.style,
                        MagicLineShape.fade(time,effect.style.life()),time,strand);
                else MagicLineRenderer.draw(vertices,event.camera().getPosition(),points,effect.style,
                    MagicLineShape.fade(time,effect.style.life()),time,strand,closed,effect.pattern!=MagicLinePattern.WAVY);
            }
        }
        var mesh=vertices.build();if(mesh!=null)com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(mesh);
    }

    public static final class Builder {
        private MagicLineStyle style=MagicLineStyle.DEFAULT;
        private MagicLinePattern pattern=MagicLinePattern.WAVY;
        private Vec3 direction;
        private Builder() {}
        /** Geometry preset, default WAVY. Preserves all style settings; null is rejected. */
        public Builder pattern(MagicLinePattern value) {pattern=Objects.requireNonNull(value,"pattern");return this;}
        /** Five rounded petals with flowing ribbons. Same settings and admission rules as the default. */
        public Builder flowerFlow() {return pattern(MagicLinePattern.FLOWER_FLOW);}
        /** Three tilted rings with rotating gaps and highlights. Speed 0 freezes the rings. */
        public Builder spinningRings() {return pattern(MagicLinePattern.SPINNING_RINGS);}
        /** Flower, flowing current and counter-rotating rings together. */
        public Builder bloomCurrent() {return pattern(MagicLinePattern.BLOOM_CURRENT);}
        /** A rising braid with a broad middle and two outer wisps. Speed 0 freezes the rotation. */
        public Builder referenceVortex() {return pattern(MagicLinePattern.REFERENCE_VORTEX);}
        /** Immutable settings to copy, replacing all current appearance and motion settings. */
        public Builder style(MagicLineStyle value) {style=Objects.requireNonNull(value,"style");return this;}
        /** Span 1..16 blocks; default 8. */
        public Builder length(float value) {style=style.withLength(value);return this;}
        /** Wave radius scale 0..4 blocks; default 1.25. */
        public Builder amplitude(float value) {style=style.withAmplitude(value);return this;}
        /** Bright line half-width .01...25 blocks; default .065. */
        public Builder width(float value) {style=style.withWidth(value);return this;}
        /** Number of ribbons, 1..9; default 7. */
        public Builder strands(int value) {style=style.withStrands(value);return this;}
        /** Animation speed 0..4, default 1; zero freezes motion, including spark emission. */
        public Builder speed(float value) {style=style.withSpeed(value);return this;}
        /** Lifetime 10..1200 ticks, default 160; 20 ticks = one second. */
        public Builder life(int value) {style=style.withLife(value);return this;}
        /** RGB halo/spark tint, 0x000000..0xFFFFFF; default 0x39DFFF. */
        public Builder color(int value) {style=style.withColor(value);return this;}
        /** Local sharpness .25..4, default 1. Last sharpness/blur setter wins. */
        public Builder sharpness(float value) {style=style.withSharpness(value);return this;}
        /** Local blur .25..4, same scale as the debug menu. Last sharpness/blur setter wins. */
        public Builder blur(float value) {style=style.withBlur(value);return this;}
        /** Stores a legacy grid value from 0 to 4. The ribbon uses its authored bands. */
        public Builder pixelization(float value) {style=style.withPixelization(value);return this;}
        /** Deterministic variation seed; default 42. */
        public Builder seed(long value) {style=style.withSeed(value);return this;}
        /**
         * Fixed flow axis; any finite nonzero vector, normalized automatically. Default is
         * horizontal across the spawning player's view. The effect never follows the camera.
         */
        public Builder direction(Vec3 value) {
            Objects.requireNonNull(value,"direction");
            double scale=Math.max(Math.abs(value.x),Math.max(Math.abs(value.y),Math.abs(value.z)));
            if(!Double.isFinite(scale) || scale==0)
                throw new IllegalArgumentException("Direction must be finite and nonzero");
            direction=new Vec3(value.x/scale,value.y/scale,value.z/scale).normalize();return this;
        }
        /** Client thread. Copies settings and returns an owned handle; see admission rules on {@link MagicLines}. */
        public MagicLines spawn(Vec3 center) {return new MagicLines(center,direction,style,pattern);}
    }
}
