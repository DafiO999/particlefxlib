package dev.particlefxlib.showcase;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import dev.particlefxlib.api.animation.OrbEffects;
import dev.particlefxlib.api.client.*;
import dev.particlefxlib.api.network.NetworkEffects;
import dev.particlefxlib.api.style.*;
import dev.particlefxlib.internal.client.NetworkEffectClient;
import dev.particlefxlib.internal.network.EffectPayload;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Native lifecycle, rendering and real integrated-server payload checks, followed by one effects-only photo. */
final class EmitterUpdateQa {
    private static final boolean CONTROLS=System.getProperty("particlefxlib.showcase.scene","").equals("emitter-controls");
    private static final java.util.concurrent.atomic.AtomicReference<ParticleEmitter> SELF=new java.util.concurrent.atomic.AtomicReference<>();
    private static ParticleEmitter child;
    private static final UUID OWNER=UUID.fromString("5deabb30-4627-4737-a929-b2c0adc351e6");
    private static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("particlefxlib","emitter_qa");
    private static final LifetimeCurves CURVES=LifetimeCurves.DEFAULT.withSize(FloatCurve.smooth(.5f,1.5f))
        .withOpacity(FloatCurve.linear(1,.3f)).withColor(ColorGradient.between(0x75E9E3,0xF595C9));
    private static final List<ParticleEmitter> HANDLES=new ArrayList<>();
    private static ParticleEmitter basic,attached,block,blockEntity,cloud,quality,guard;
    private static ArmorStand target;
    private static BlockPos blockPos,chestPos;
    private static Vec3 moving;
    private static long frozen,age,checkpoint,full,previous;
    private static volatile NetworkEffects.SentEffect sent;
    private static volatile String networkError;
    private static SoftOrbParticle unrelated;
    private static int photoFrame;

    static void tick(int frame,Minecraft mc,Vec3 center) {
        if(frame<0)return;
        if(CONTROLS) {
            if(frame==0)SELF.set(Particles.orb().emitter().particlesPerSecond(640).follow(()->{
                SELF.get().stop();
                child=Particles.orb().emitter().follow(()->(Vec3)null).start();
                return center;
            }).start());
            if(frame==8) {
                require(SELF.get().isStopped() && SELF.get().emittedParticles()==0,"Self-cancellation emitted after stop");
                require(child!=null && child.isStopped(),"Reentrant admission or null-target cleanup failed");
                require(particles(mc).isEmpty(),"Control callbacks retained particles");
                LogUtils.getLogger().info("EMITTER CONTROLS QA PASS: self-cancellation is immediate; reentrant child admission is safe; null targets clean up");
            }
            // Let fresh terrain generation settle before asking Minecraft to flush the disposable world.
            if(frame==160)mc.stop();
            return;
        }
        require(networkError==null,"Server send failed: "+networkError);
        if(frame==0) {
            if(!mc.getWindow().isFullscreen())mc.getWindow().toggleFullScreen();
            NetworkEffects.register(ID,OrbEffects.orbit(0x75E9E3).withCurves(CURVES));
            ParticleAppearance.setOwner(OWNER,new ParticleAppearance.Profile(.75f,1));
            checkCurveVertices(mc,center);
            var source=Particles.orb(OrbStyle.GLOW.withTrail(TrailStyle.NONE)).size(.12f).life(40).color(0x75E9E3);
            try(var scope=ParticleAppearance.forOwner(OWNER)) {
                basic=keep(source.emitter().at(center.add(-3,0,0)).particlesPerSecond(20).distanceScaling(false).duration(60).start());
            }
            source.color(0xFF0000).life(1200); // Must not alter this emitter's snapshot.
            target=new ArmorStand(mc.level,center.x+3,center.y,center.z);target.setId(-9001);
            target.setInvisible(true);target.setNoGravity(true);mc.level.addEntity(target);
            attached=keep(Particles.orb(OrbStyle.SPARK).life(30).emitter().follow(target).offset(0,.5,0)
                .particlesPerSecond(20).distanceScaling(false).start());
            blockPos=BlockPos.containing(center.add(-4,-2,0));chestPos=blockPos.offset(1,0,0);
            mc.level.setBlock(blockPos,Blocks.STONE.defaultBlockState(),3);mc.level.setBlock(chestPos,Blocks.CHEST.defaultBlockState(),3);
            block=keep(Particles.mist().life(20).emitter().follow(blockPos).particlesPerSecond(5).distanceScaling(false).start());
            var chest=mc.level.getBlockEntity(chestPos);require(chest!=null,"Missing block-entity target");
            blockEntity=keep(Particles.mist().life(20).emitter().follow(chest).particlesPerSecond(5).distanceScaling(false).start());
            cloud=keep(Particles.cloud().count(3).life(20).curves(CURVES).emitter().at(center.add(0,-1,0))
                .emissionsPerSecond(4).distanceScaling(false).duration(45).start());
            LogUtils.getLogger().info("EMITTER UPDATE QA: lifecycle, attachments, curves, budgets and real network delivery started");
        }
        if(frame==10) {
            var owned=particles(mc).stream().filter(p->OWNER.equals(p.owner())).toList();
            require(!owned.isEmpty() && owned.stream().allMatch(p->p.qaColor()==0x75E9E3),"Builder snapshot or owner scope was lost");
            require(particles(mc).stream().anyMatch(p->p.curves().equals(CURVES)),"Cloud emitter lost lifetime curves");
        }
        if(frame==20) {basic.pause();frozen=basic.emittedParticles();age=basic.ageTicks();require(basic.isPaused(),"Pause state wrong");}
        if(frame==30) {
            require(basic.emittedParticles()==frozen && basic.ageTicks()==age,"Pause emitted particles or advanced duration");
            basic.resume();require(basic.isRunning(),"Resume failed");
            target.setPos(center.x+5,center.y,center.z);
            mc.level.setBlock(blockPos,Blocks.AIR.defaultBlockState(),3);mc.level.setBlock(chestPos,Blocks.AIR.defaultBlockState(),3);
        }
        if(frame==32)require(basic.emittedParticles()-frozen<=3,"Resume produced a catch-up burst");
        if(frame==38) {
            require(block.isStopped() && blockEntity.isStopped(),"Removed block targets retained emission");
            require(particles(mc).stream().anyMatch(p->p.getBoundingBox().getCenter().x>center.x+4.5),"Emitter did not follow the moving entity");
        }
        if(frame==45)target.discard();
        if(frame==50)require(attached.isStopped(),"Removed entity retained emission");
        if(frame==90) {
            require(basic.isStopped() && cloud.isStopped(),"Finite emitters did not stop");basic.resume();require(!basic.isRunning(),"Stopped emitter restarted");stopAll();
        }
        if(frame==100) {
            moving=center;mc.options.particles().set(ParticleStatus.MINIMAL);
            quality=keep(Particles.orb().life(10).emitter().follow(()->moving).particlesPerSecond(20).start());
        }
        if(frame==110) {require(quality.emittedParticles()==0,"Minimal emitted particles");mc.options.particles().set(ParticleStatus.ALL);checkpoint=quality.emittedParticles();}
        if(frame==130) {full=quality.emittedParticles()-checkpoint;require(full>=18 && full<=22,"Full emission rate wrong");checkpoint=quality.emittedParticles();mc.options.particles().set(ParticleStatus.DECREASED);}
        if(frame==150) {
            long reduced=quality.emittedParticles()-checkpoint;require(reduced>=8 && reduced<=12,"Decreased did not scale emission");
            mc.options.particles().set(ParticleStatus.ALL);moving=mc.player.position().add(0,0,100);
        }
        if(frame==152)checkpoint=quality.emittedParticles();
        if(frame==170) {require(quality.emittedParticles()==checkpoint,"Distant emitter was not culled");moving=center;}
        if(frame==172)require(quality.emittedParticles()-checkpoint<=3,"Range re-entry produced a catch-up burst");
        if(frame==190)stopAll();
        if(frame==220) {
            for(int i=0;i<8;i++)keep(Particles.orb().life(12).emitter().at(center).particlesPerSecond(640).distanceScaling(false).start());
            for(int i=0;i<56;i++)keep(Particles.orb().emitter().at(center).particlesPerSecond(0).start());
            require(HANDLES.stream().filter(ParticleEmitter::isRunning).count()==64,"Emitter admission cap wrong");
            require(!Particles.orb().emitter().at(center).start().isRunning(),"65th emitter exceeded the cap");previous=total();
        }
        if(frame>220 && frame<250) {
            long next=total();require(next-previous<=ParticleEmitter.MAX_PER_TICK,"Shared per-tick budget exceeded");previous=next;
            require(particles(mc).size()<=256,"Native group cap exceeded");
        }
        if(frame==250)stopAll();
        if(frame==280)require(particles(mc).isEmpty(),"Stopped emitters retained old particles");
        if(frame==300 || frame==360 || frame==420)send(mc,center,(frame-300)/60);
        if(frame==315 || frame==375 || frame==435) {
            require(sent!=null && sent.recipientCount()==1,"Network payload did not negotiate with the observing client");
            require(OrbAnimationEngine.qaStats()[0]==1,"Client did not accept network effect");
            var nativeScene=particles(mc).stream().filter(p->p!=unrelated).toList();
            require(!nativeScene.isEmpty() && nativeScene.stream().allMatch(p->OWNER.equals(p.owner()) && p.curves().equals(CURVES)),"Network playback lost curves or delayed-layer owner");
        }
        if(frame==318)unrelated=Particles.orb().life(160).spawn(center.add(0,-3,0));
        if(frame==318 || frame==378 || frame==438)mc.getSingleplayerServer().execute(()->{try {sent.stop();sent.stop();}catch(Throwable e){networkError=e.toString();}});
        if(frame==335 || frame==395 || frame==455) {
            require(OrbAnimationEngine.qaStats()[0]==0,"Network stop retained its scene");
            require(unrelated.isAlive(),"Network stop touched another effect");
        }
        if(frame==470) {
            unrelated.remove();
            NetworkEffectClient.play(new EffectPayload(ResourceLocation.fromNamespaceAndPath("minecraft","the_nether"),ID,UUID.randomUUID(),null,center,center,1,mc.level.getGameTime()));
            NetworkEffectClient.play(new EffectPayload(mc.level.dimension().location(),ID,UUID.randomUUID(),null,center,center,1,0));
            require(OrbAnimationEngine.qaStats()[0]==0,"Wrong-dimension or expired request was accepted");
        }
        if(frame==490) {
            guard=keep(Particles.orb().emitter().at(center).start());
            keep(Particles.orb().emitter().follow(()->(Vec3)null).start());
        }
        if(frame==495) {
            require(HANDLES.stream().filter(ParticleEmitter::isStopped).count()>=1,"Null target retained emission");
            var level=mc.level;
            try {mc.level=null;ParticleEmitter.tick(new ClientTickEvent.Post());require(guard.isStopped(),"World unload retained emitter");}
            finally {mc.level=level;}
            stopAll();
        }
        if(frame==510) {
            keep(Particles.cloud().color(0x85D6DE).count(4).size(1.4).life(80).puffSize(.55f).opacity(.45f).pixelization(1)
                .colorOverLife(0x85D6DE,0xB89AE9).emitter().at(center.add(-3,-.7,0)).emissionsPerSecond(3).distanceScaling(false).start());
            keep(Particles.orb(OrbStyle.GLOW.withTrail(TrailStyle.WISP)).size(.18f).life(60).velocity(0,.035,0).curves(CURVES)
                .emitter().follow(()->center.add(Math.sin(photoFrame*.1)*1.2,Math.cos(photoFrame*.1)*.9,0)).particlesPerSecond(30).distanceScaling(false).start());
            keep(Particles.orb(OrbStyle.SPARK.withTrail(TrailStyle.RIBBON)).size(.16f).life(45).velocity(0,.045,0).pixelization(2)
                .colorOverLife(0xFFD38B,0xF59FD5).sizeOverLife(1.2f,.2f).opacityOverLife(1,.2f)
                .emitter().at(center.add(3,-.8,0)).particlesPerSecond(20).spread(.65).distanceScaling(false).start());
        }
        if(frame>=510)photoFrame++;
        if(frame==570) {
            require(mc.screen==null && mc.options.hideGui && particles(mc).size()>25,"Showcase did not render native emitted particles");
            Screenshot.grab(mc.gameDirectory,"emitter-update.png",mc.getMainRenderTarget(),message->{});
        }
        if(frame==600)stopAll();
        if(frame==720) {
            require(particles(mc).isEmpty() && ParticleAppearance.owner()==null && ParticleAppearance.sharpness()==1 && ParticleAppearance.pixelization()==0,"Final emitter cleanup leaked particles or appearance");
            LogUtils.getLogger().info("EMITTER UPDATE QA PASS: snapshots, entity/block/block-entity attachment, removal/world cleanup, duration, pause/resume, Minimal/Decreased/range/no catch-up, 64 handles/32 submissions per tick/native cap, native curve vertices and restoration, real tracking/nearby/player payloads and scoped cancellation; one effects-only photo");
            mc.stop();
        }
    }
    private static void send(Minecraft mc,Vec3 center,int mode) {
        sent=null;mc.getSingleplayerServer().execute(()->{
            try {
                var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                var request=NetworkEffects.effect(ID).at(center).owner(OWNER);
                sent=mode==0 ? request.sendToTracking(player) : mode==1 ? request.sendToNearby(player.serverLevel()) : request.sendToPlayer(player);
            } catch(Throwable e) {networkError=e.toString();}
        });
    }
    private static void checkCurveVertices(Minecraft mc,Vec3 center) {
        var curve=LifetimeCurves.DEFAULT.withSize(FloatCurve.linear(.5f,1.5f)).withOpacity(FloatCurve.linear(.8f,.2f))
            .withColor(ColorGradient.between(0x0080FF,0xFF8000));
        var probe=new CurveProbe(mc,center);probe.curves(curve);
        for(int age:new int[]{25,75}) {
            probe.prepare(age);var vertices=new ProbeVertices();probe.render(vertices,mc.gameRenderer.getMainCamera(),1);
            int expected=curve.color().sample(age/100f);
            require(vertices.points.size()==4 && Math.abs(vertices.r-(expected>>16&255))<=1 && Math.abs(vertices.b-(expected&255))<=1,"Curve RGB did not reach native vertices");
            require(Math.abs(vertices.a-255*curve.opacityScale(age/100f))<=1,"Curve opacity did not reach native vertices");
            double edge=vertices.points.get(0).distanceTo(vertices.points.get(1));
            require(Math.abs(edge-curve.sizeScale(age/100f))<1e-4,"Curve size did not reach native vertices");
            require(probe.qaColor()==0xFFFFFF && probe.getQuadSize(1)==.5f,"Rendering permanently mutated authored values");
        }
    }
    private static final class CurveProbe extends SoftOrbParticle {
        CurveProbe(Minecraft mc,Vec3 p) {super(mc.level,p.x,p.y,p.z,0,0,0,sprites(),123);style(OrbStyle.GLOW.withTrail(TrailStyle.NONE));lifetime=100;}
        void prepare(int value) {age=value;alpha=1;quadSize=.5f;setColor(1,1,1);}
    }
    private static final class ProbeVertices implements VertexConsumer {
        final List<Vec3> points=new ArrayList<>();int r,b,a;
        public VertexConsumer addVertex(float x,float y,float z) {points.add(new Vec3(x,y,z));return this;}
        public VertexConsumer setColor(int r,int g,int b,int a) {this.r=r;this.b=b;this.a=a;return this;}
        public VertexConsumer setUv(float u,float v) {return this;}
        public VertexConsumer setUv1(int u,int v) {return this;}
        public VertexConsumer setUv2(int u,int v) {return this;}
        public VertexConsumer setNormal(float x,float y,float z) {return this;}
    }
    private static ParticleEmitter keep(ParticleEmitter e) {HANDLES.add(e);return e;}
    private static long total() {return HANDLES.stream().mapToLong(ParticleEmitter::emittedParticles).sum();}
    private static void stopAll() {HANDLES.forEach(ParticleEmitter::stop);HANDLES.clear();}
    private static List<SoftOrbParticle> particles(Minecraft mc) {
        var result=new ArrayList<SoftOrbParticle>();mc.particleEngine.iterateParticles(p->{if(p instanceof SoftOrbParticle orb && orb.isAlive())result.add(orb);});return result;
    }
    private static void require(boolean ok,String message) {if(!ok)throw new IllegalStateException("EMITTER UPDATE QA FAIL: "+message);}
}
