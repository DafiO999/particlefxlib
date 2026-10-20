package dev.particlefxlib.api.animation;

import static dev.particlefxlib.api.animation.OrbEffect.Role.*;

/** Deterministic physical body for one layer member; late packets replay the same fixed steps. */
public final class OrbMotion {
    public record Appearance(float scale,float alpha,float pearl) {}
    private final OrbEffect effect;
    private final OrbEffect.Layer layer;
    private final int index,globalIndex,birth;
    private final double scale,variation;
    private final OrbVector outward;
    private final OrbPhysics.Body body;
    private int simulated;
    private boolean released;
    private double maxAcceleration,maxSpeed;
    public OrbMotion(OrbEffect effect,OrbEffect.Layer layer,int index,int globalIndex,int seed,double strength) {
        this.effect=java.util.Objects.requireNonNull(effect);this.layer=java.util.Objects.requireNonNull(layer);
        if(index<0 || index>=layer.count() || !Double.isFinite(strength) || strength<=0 || strength>3.5)throw new IllegalArgumentException("Invalid animation body");
        this.index=index;this.globalIndex=globalIndex;scale=Math.min(1.6,Math.sqrt(strength));birth=effect.timeline().phase(layer.phase()).start();
        variation=Math.floorMod((seed&65535)*31+globalIndex*73,65521)/65521.;
        outward=OrbVector.sphere(globalIndex+(seed&255)*131,128);
        body=new OrbPhysics.Body(initial());simulated=birth;
    }
    public OrbEffect.Layer layer() { return layer; }
    public OrbVector position() { return body.position(); }
    public OrbVector velocity() { return body.velocity(); }
    public double maxAcceleration() { return maxAcceleration; }
    public double maxSpeed() { return maxSpeed; }
    public int simulated() { return simulated; }
    private OrbVector initial() {
        if(layer.role()==CHARGE)return outward.scale(layer.radius()*scale);
        if(layer.role()==SPARK)return outward.scale(layer.radius()*scale).add(center(effect.timeline(),birth).scale(scale));
        if(layer.role()==SHOCKWAVE)return waveDirection().scale(layer.radius()*scale).add(center(effect.timeline(),birth).scale(scale));
        return target(birth);
    }
    public static OrbVector center(OrbTimeline timeline,double tick) {
        double t=timeline.eased("flight",tick), end=timeline.phase("collapse").start();
        if(tick>=end)return OrbVector.ZERO;
        return new OrbVector(Math.sin(t*Math.PI*2)*1.45,Math.sin(t*Math.PI)*1.9,Math.sin(t*Math.PI)*.9);
    }
    private OrbVector waveDirection() {
        double angle=index*Math.PI*2/layer.count();return new OrbVector(Math.cos(angle),0,Math.sin(angle)).rotateX(layer.tilt());
    }
    private OrbVector target(double tick) {
        var timeline=effect.timeline();var center=center(timeline,tick);
        if(layer.role()==CORE || layer.role()==HALO)return center.scale(scale);
        double gather=timeline.eased("gather",tick), collapse=timeline.eased("collapse",tick);
        double angle=layer.spin()*tick+.5*layer.spinAcceleration()*tick*tick+index*Math.PI*2/layer.count();
        double radius=layer.radius()*(.05+.95*gather)*(1-collapse);
        if(layer.role()==SATELLITE)radius*=1+.18*Math.sin(tick*.09+index);
        if(layer.role()==CHARGE) {
            double pull=Math.pow(timeline.progress("gather",tick),2.7);
            radius=layer.radius()*(1-pull);
        }
        var local=new OrbVector(Math.cos(angle)*radius,0,Math.sin(angle)*radius)
            .rotateX(layer.tilt()+.32*Math.sin(tick*.023+(globalIndex-index)*.07))
            .rotateY(.2*Math.sin(tick*.035+(globalIndex-index)*.03));
        return local.add(center).scale(scale);
    }
    public void advanceTo(int tick) {
        int end=Math.min(tick,effect.timeline().duration());
        while(simulated<end) {
            integrate(simulated+.5);integrate(simulated+1.);simulated++;
        }
    }
    private void integrate(double tick) {
        var role = layer.role();
        int burst = effect.timeline().phase("burst").start();
        boolean scattering = role == SPARK || role == SHOCKWAVE
            || tick >= burst && role != CORE && role != HALO && role != CHARGE;
        var acceleration = (scattering ? scatter(tick, burst) : attract(tick)).limited(.8 * scale);
        double drag = scattering ? layer.drag() + variation * .008 : 0;
        body.advance(acceleration, drag, .5, 1.2 * scale);
        maxAcceleration = Math.max(maxAcceleration, acceleration.length());
        maxSpeed = Math.max(maxSpeed, body.velocity().length());
    }

    private OrbVector scatter(double tick, int burst) {
        var role = layer.role();
        var direction = role == SHOCKWAVE ? waveDirection() : outward;
        if (!released) {
            // Preserve orbit momentum while the blast reverses inward radial motion.
            var velocity = body.velocity();
            var tangent = velocity.subtract(direction.scale(velocity.dot(direction)));
            body.impulse(tangent.scale(.18).subtract(velocity));
            body.impulse(direction.scale((role == SHOCKWAVE ? .10 : .045 + .025 * variation) * scale));
            released = true;
        }
        double elapsed = Math.max(0, tick - (role == SPARK || role == SHOCKWAVE ? birth : burst));
        double envelope = Math.exp(-elapsed / (role == SHOCKWAVE ? 10 : 18));
        return direction.scale(layer.outwardAcceleration() * envelope * (.75 + .5 * variation) * scale)
            .add(new OrbVector(.0009 * Math.sin(tick * .2 + globalIndex), role == SHOCKWAVE ? 0 : -.0015 * scale, 0));
    }

    private OrbVector attract(double tick) {
        var timeline = effect.timeline();
        var aim = target(tick);
        var aimVelocity = target(tick + .25).subtract(target(tick - .25)).scale(2);
        double stiffness = layer.stiffness(), damping = layer.damping();
        if (layer.role() == CHARGE) stiffness *= .25 + 2.5 * Math.pow(timeline.progress("gather", tick), 2);
        if (tick >= timeline.phase("collapse").start()) {
            stiffness = Math.max(.2, stiffness);
            damping = Math.max(.62, damping);
        }
        return body.spring(aim, aimVelocity, stiffness, damping);
    }
    public boolean alive(int tick) { return tick<effect.timeline().duration() && tick<birth+layer.life() && (layer.role()!=CORE && layer.role()!=HALO || tick<effect.timeline().phase("burst").start()+14); }
    public Appearance appearance(double tick) {
        var timeline=effect.timeline();double burstAge=tick-timeline.phase("burst").start();
        double sinceBirth=tick-birth, gather=timeline.eased("gather",tick), collapse=timeline.eased("collapse",tick);
        double fade=OrbTimeline.Ease.SMOOTH.apply(sinceBirth/5), end=OrbTimeline.Ease.SMOOTH.apply((Math.min(timeline.duration(),birth+layer.life())-tick)/18);
        double size=1, alpha=fade*end, pearl=0;
        switch(layer.role()) {
            case CORE, HALO -> {
                size=(.07+.93*gather)*(1+.09*Math.sin(tick*(.16+tick*.002)))*(1+collapse*.65);
                if(burstAge>=0) { size=1.7+burstAge*.22;alpha=fade*Math.pow(Math.max(0,1-burstAge/14),2);pearl=1; }
                if(layer.role()==HALO)alpha*=.18;
            }
            case RING, SATELLITE -> {
                alpha*=OrbTimeline.Ease.SMOOTH.apply((tick-index*.32)/8);
                size=.5+.5*gather;
                if(burstAge>=0) { size*=.65+.35*variation;pearl=1; }
                else size*=1+.08*Math.sin(tick*.18+index);
            }
            case CHARGE -> { size=.6+variation*.6;alpha*=Math.pow(Math.max(0,1-timeline.progress("gather",tick)),.4); }
            case SHOCKWAVE -> { alpha*=Math.exp(-sinceBirth/9);size=1+sinceBirth*.01; }
            case SPARK -> { size=.5+variation*1.5;pearl=1; }
        }
        return new Appearance((float)(size*scale),(float)Math.clamp(alpha,0,1),(float)pearl);
    }
}
