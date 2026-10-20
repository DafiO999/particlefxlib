package dev.particlefxlib.api.animation;

/** Acceleration, spring attraction, momentum, impulses and exponential air resistance. */
public final class OrbPhysics {
    public static final class Body {
        private OrbVector position,velocity=OrbVector.ZERO;
        public Body(OrbVector position) { this.position=java.util.Objects.requireNonNull(position); }
        public OrbVector position() { return position; }
        public OrbVector velocity() { return velocity; }
        public void impulse(OrbVector impulse) { velocity=velocity.add(impulse); }
        public OrbVector spring(OrbVector target,OrbVector targetVelocity,double stiffness,double damping) {
            return target.subtract(position).scale(stiffness).add(targetVelocity.subtract(velocity).scale(damping));
        }
        public void advance(OrbVector acceleration,double drag,double dt,double maxSpeed) {
            if (!Double.isFinite(drag+dt+maxSpeed) || drag<0 || dt<=0 || dt>1 || maxSpeed<=0) throw new IllegalArgumentException("Invalid physics step");
            velocity=velocity.add(acceleration.scale(dt)).scale(Math.exp(-drag*dt)).limited(maxSpeed);
            position=position.add(velocity.scale(dt));
        }
    }
    private OrbPhysics() {}
}
