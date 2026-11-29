package dev.particlefxlib.examples;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.animation.OrbVector;
import dev.particlefxlib.api.client.CastingOrbMaterial;
import dev.particlefxlib.api.client.ParticleRenderEvent;
import dev.particlefxlib.api.client.SoftOrbParticle;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.MistStyle;
import dev.particlefxlib.examples.ShowcaseCatalog.Mode;
import dev.particlefxlib.examples.ShowcaseCatalog.Variant;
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

/** Finite, owned showcases with one authored look per effect. */
@EventBusSubscriber(modid=ParticleFXLib.ID,value=Dist.CLIENT)
public final class ShowcasePlayer implements AutoCloseable {
    private static final Set<ShowcasePlayer> ACTIVE=new LinkedHashSet<>();
    private static final Variant[] VARIANTS=Variant.values();
    private static final SimpleParticleCatalog.Variant[] SIMPLE_VARIANTS=SimpleParticleCatalog.Variant.values();
    private final List<SoftOrbParticle> particles=new ArrayList<>();
    private final ClientLevel level;
    private final Vec3 center,right,depth;
    private final boolean tour;
    private Variant variant;
    private SimpleParticleCatalog.Variant simpleVariant;
    private boolean closed=true,started;
    private int age;

    public static ShowcasePlayer play(Variant variant, Vec3 center) {
        return create(Objects.requireNonNull(variant), null, center, false);
    }

    public static ShowcasePlayer playSimple(SimpleParticleCatalog.Variant variant, Vec3 center) {
        return create(null, Objects.requireNonNull(variant), center, false);
    }

    public static ShowcasePlayer tour(Vec3 center) { return create(VARIANTS[0], null, center, true); }
    public static ShowcasePlayer simpleTour(Vec3 center) { return create(null, SIMPLE_VARIANTS[0], center, true); }

    /** Legacy preview entry point. Uses the authored look. */
    @Deprecated
    public static ShowcasePlayer play(Variant variant, Mode mode, Vec3 center) {
        Objects.requireNonNull(mode);
        return play(variant, center);
    }

    /** Legacy entry point. Shows the effect once in its authored look. */
    @Deprecated
    public static ShowcasePlayer compare(Variant variant, Vec3 center) { return play(variant, center); }

    @Deprecated
    public static ShowcasePlayer tour(Mode mode, Vec3 center) {
        Objects.requireNonNull(mode);
        return tour(center);
    }

    @Deprecated
    public static ShowcasePlayer playSimple(SimpleParticleCatalog.Variant variant, Mode mode, Vec3 center) {
        Objects.requireNonNull(mode);
        return playSimple(variant, center);
    }

    /** Legacy entry point. Shows the three size and color samples in one column. */
    @Deprecated
    public static ShowcasePlayer compareSimple(SimpleParticleCatalog.Variant variant, Vec3 center) {
        return playSimple(variant, center);
    }

    @Deprecated
    public static ShowcasePlayer simpleTour(Mode mode, Vec3 center) {
        Objects.requireNonNull(mode);
        return simpleTour(center);
    }

    @Deprecated
    public static ShowcasePlayer play(Variant variant, ShowcaseAppearance appearance, Vec3 center) {
        Objects.requireNonNull(appearance);
        return play(variant, center);
    }

    @Deprecated
    public static ShowcasePlayer tour(ShowcaseAppearance appearance, Vec3 center) {
        Objects.requireNonNull(appearance);
        return tour(center);
    }

    @Deprecated
    public static ShowcasePlayer playSimple(SimpleParticleCatalog.Variant variant, ShowcaseAppearance appearance, Vec3 center) {
        Objects.requireNonNull(appearance);
        return playSimple(variant, center);
    }

    @Deprecated
    public static ShowcasePlayer simpleTour(ShowcaseAppearance appearance, Vec3 center) {
        Objects.requireNonNull(appearance);
        return simpleTour(center);
    }

    private ShowcasePlayer(Variant variant, SimpleParticleCatalog.Variant simpleVariant, Vec3 center, boolean tour) {
        this.variant=variant;this.simpleVariant=simpleVariant;this.center=center;this.tour=tour;
        var mc=Minecraft.getInstance();level=mc.level;
        var look=mc.player==null ? new Vec3(0,0,-1) : mc.player.getLookAngle();
        var horizontal=new Vec3(-look.z,0,look.x).normalize();
        right=horizontal.lengthSqr()<.1 ? new Vec3(1,0,0) : horizontal;
        depth=new Vec3(-right.z,0,right.x);
    }

    private static ShowcasePlayer create(Variant variant, SimpleParticleCatalog.Variant simpleVariant, Vec3 center, boolean tour) {
        Objects.requireNonNull(center,"center");
        if(!Double.isFinite(center.x+center.y+center.z))throw new IllegalArgumentException("Center must be finite");
        var show=new ShowcasePlayer(variant,simpleVariant,center,tour);
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null || SoftOrbParticle.sprites()==null
            || mc.options.particles().get()==ParticleStatus.MINIMAL || ACTIVE.size()>=2
            || center.distanceToSqr(mc.player.position())>32*32)return show;
        show.closed=false;ACTIVE.add(show);
        return show; // Spawn on the next client tick, after replaced particles leave the native group.
    }

    public boolean isPlaying() {return !closed;}
    /** Null for a simple-particle preview; use simpleVariant() for that preview's definition. */
    public Variant variant() {return variant;}
    public SimpleParticleCatalog.Variant simpleVariant() {return simpleVariant;}
    public int duration() {return tour ? (simpleVariant==null ? VARIANTS.length : SIMPLE_VARIANTS.length)*ShowcaseCatalog.SLOT : ShowcaseCatalog.DURATION;}
    public int liveParticles() {return (int)particles.stream().filter(SoftOrbParticle::isAlive).count();}

    private Vec3 world(OrbVector point) {
        return center.add(right.scale(point.x())).add(0,point.y(),0).add(depth.scale(point.z()));
    }
    private int localAge() {return tour ? age%ShowcaseCatalog.SLOT : age;}

    private void spawnParticles() {
        clearParticles();
        if(simpleVariant!=null) {
            // Keep one particle per size and color sample on Decreased.
            for(int row=0;row<SimpleParticleCatalog.ROWS;row++) {
                var particle=new SimpleOrb(this,row);
                particles.add(particle);Minecraft.getInstance().particleEngine.add(particle);
            }
            return;
        }
        int stride=Minecraft.getInstance().options.particles().get()==ParticleStatus.DECREASED ? 2 : 1;
        for(int index=0;index<variant.count;index+=stride) {
            var particle=new GalleryOrb(this,index);
            particles.add(particle);Minecraft.getInstance().particleEngine.add(particle);
        }
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();
        for(var show:List.copyOf(ACTIVE)) {
            if(mc.level!=show.level || mc.player==null || mc.options.particles().get()==ParticleStatus.MINIMAL
                || mc.player.position().distanceToSqr(show.center)>32*32) {show.close();continue;}
            if(mc.isPaused())continue;
            if(!show.started) {show.started=true;show.spawnParticles();continue;}
            if(++show.age>=show.duration()) {show.close();continue;}
            if(show.tour && show.age%ShowcaseCatalog.SLOT==0) {
                int index=show.age/ShowcaseCatalog.SLOT;
                if(show.simpleVariant==null)show.variant=VARIANTS[index];else show.simpleVariant=SIMPLE_VARIANTS[index];
                show.spawnParticles();
            } else if(show.localAge()==ShowcaseCatalog.DURATION+1)show.clearParticles();
        }
    }

    @SubscribeEvent public static void render(ParticleRenderEvent event) {
        if(ACTIVE.stream().noneMatch(show -> show.started && show.localAge()<ShowcaseCatalog.DURATION
            && show.variant==Variant.COMETS))return;
        var mc=Minecraft.getInstance();
        var oldShader=RenderSystem.getShader();int oldTexture=RenderSystem.getShaderTexture(0);
        var buffers=mc.renderBuffers().bufferSource();
        boolean casting=false;
        try {
            for(var show:ACTIVE) {
                if(!show.started || show.localAge()>=ShowcaseCatalog.DURATION)continue;
                double time=Math.max(0,show.localAge()-1+event.partialTick());
                if(show.variant==Variant.COMETS)for(int i=0;i<24;i+=8) {
                    var sample=ShowcaseCatalog.sample(show.variant,i,time,ShowcaseCatalog.SEED);
                    var point=show.world(sample.position());
                    var pose=pose(event,point);
                    var style=OrbStyle.DEFAULT.withOpacity(sample.opacity());
                    CastingOrbMaterial.draw(pose.last(),buffers,.3f,ShowcaseCatalog.color(show.variant,i),
                        ShowcaseCatalog.materialSeed(show.variant,i,ShowcaseCatalog.SEED),style);
                    casting=true;
                }
            }
            if(casting)buffers.endBatch();
        } finally {
            RenderSystem.setShader(() -> oldShader);RenderSystem.setShaderTexture(0,oldTexture);
            RenderSystem.enableDepthTest();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.depthMask(false);
        }
    }

    private static PoseStack pose(ParticleRenderEvent event,Vec3 point) {
        var p=new PoseStack();var eye=event.camera().getPosition();
        p.translate(point.x-eye.x,point.y-eye.y,point.z-eye.z);p.mulPose(event.camera().rotation());
        return p;
    }

    private void clearParticles() {particles.forEach(SoftOrbParticle::remove);particles.clear();}
    @Override public void close() {if(closed)return;closed=true;clearParticles();ACTIVE.remove(this);}

    private static final class SimpleOrb extends SoftOrbParticle {
        private final ShowcasePlayer owner;
        private final int row;
        SimpleOrb(ShowcasePlayer owner,int row) {
            super(owner.level,owner.center.x,owner.center.y,owner.center.z,0,0,0,sprites(),
                SimpleParticleCatalog.materialSeed(owner.simpleVariant));
            this.owner=owner;this.row=row;lifetime=ShowcaseCatalog.DURATION;
            style(SimpleParticleCatalog.style(owner.simpleVariant,Mode.NORMAL));
            mistStyle(MistStyle.DEFAULT.withGrowth(1,1));
            int color=SimpleParticleCatalog.color(row);
            setColor((color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f);
            update();xo=x;yo=y;zo=z;
        }
        private void update() {
            var sample=SimpleParticleCatalog.sample(owner.simpleVariant,row,age);
            var point=owner.world(sample.position());
            setPos(point.x,point.y,point.z);quadSize=sample.size();alpha=sample.opacity();
        }
        @Override public void tick() {super.tick();if(isAlive())update();}
    }

    private static final class GalleryOrb extends SoftOrbParticle {
        private final ShowcasePlayer owner;
        private final int index;
        GalleryOrb(ShowcasePlayer owner,int index) {
            super(owner.level,owner.center.x,owner.center.y,owner.center.z,0,0,0,sprites(),
                ShowcaseCatalog.materialSeed(owner.variant,index,ShowcaseCatalog.SEED));
            this.owner=owner;this.index=index;lifetime=ShowcaseCatalog.DURATION;
            style(ShowcaseCatalog.style(owner.variant,index,Mode.NORMAL));
            int color=ShowcaseCatalog.color(owner.variant,index);
            setColor((color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f);
            update();xo=x;yo=y;zo=z;
        }
        private void update() {
            var frame=ShowcaseCatalog.sample(owner.variant,index,age,ShowcaseCatalog.SEED);
            var point=owner.world(frame.position());
            setPos(point.x,point.y,point.z);quadSize=frame.size();alpha=frame.opacity();
        }
        @Override public void tick() {super.tick();if(isAlive())update();}
    }
}
