package dev.particlefxlib.internal.client;

import dev.particlefxlib.api.animation.MistCloud;

/** Per-emission scratch: share direction math between puff placement and drift. Never shared across calls. */
public final class CloudSampler {
    private final MistCloud cloud;
    private final MistCloud.Motion motion;
    private final double phase;
    public double x,y,z,dx,dy,dz;

    public CloudSampler(MistCloud cloud,MistCloud.Motion motion,double phase) {
        if(!Double.isFinite(phase))throw new IllegalArgumentException("Invalid cloud phase");
        this.cloud=cloud;this.motion=motion;this.phase=phase-Math.floor(phase);
    }

    public void sample(int index) {
        double vertical=1-2*(index+.5)/cloud.count();
        double angle=index*2.399963229728653+phase*Math.TAU;
        double horizontal=Math.sqrt(1-vertical*vertical);
        double fraction=(index+1)*.7548776662466927+phase;
        double unitDistance=Math.cbrt(fraction-Math.floor(fraction));
        double distance=cloud.radius()*unitDistance;
        double hx=Math.cos(angle)*horizontal,hz=Math.sin(angle)*horizontal;
        var stretch=motion.stretch();
        // Preserve the reference operation order. Scaling a finished unit vector by
        // radius would round differently, especially for flattened or zero-radius clouds.
        x=hx*distance*stretch.x();y=vertical*distance*stretch.y();z=hz*distance*stretch.z();
        dx=hx*unitDistance*stretch.x()*motion.spread()+0.0;
        dy=vertical*unitDistance*stretch.y()*motion.spread()+motion.rise();
        dz=hz*unitDistance*stretch.z()*motion.spread()+0.0;
    }
}
