package dev.particlefxlib.api.animation;

/** Bounded cloud layout and lifetime envelopes. Safe on either logical side. */
public record MistCloud(int count, double radius) {
    public static final int MAX_PUFFS = 32;
    public static final MistCloud DEFAULT = new MistCloud(12, .65);

    /** Reusable ellipsoid shape and initial drift. Speeds are blocks per tick, before native drag/gravity. */
    public record Motion(OrbVector stretch,double spread,double rise) {
        public static final Motion DEFAULT=new Motion(new OrbVector(1,1,1),.035,.012);
        public Motion {
            java.util.Objects.requireNonNull(stretch,"stretch");
            if(stretch.x()<0 || stretch.y()<0 || stretch.z()<0 || stretch.x()>4 || stretch.y()>4 || stretch.z()>4)
                throw new IllegalArgumentException("Cloud stretch factors must be 0 to 4");
            if(!Double.isFinite(spread) || spread<0 || spread>.25 || !Double.isFinite(rise) || Math.abs(rise)>.25)
                throw new IllegalArgumentException("Cloud spread must be 0 to .25 and rise -.25 to .25 blocks/tick");
        }
        public Motion withStretch(double x,double y,double z) {return new Motion(new OrbVector(x,y,z),spread,rise);}
        public Motion withSpread(double speed) {return new Motion(stretch,speed,rise);}
        public Motion withRise(double speed) {return new Motion(stretch,spread,speed);}
        public OrbVector offset(OrbVector sample) {return new OrbVector(sample.x()*stretch.x(),sample.y()*stretch.y(),sample.z()*stretch.z());}
        public OrbVector velocity(OrbVector unitSample) {
            // Same component operation order, including adding zero on X/Z,
            // without the stretch, scale and rise-vector intermediate objects.
            return new OrbVector(unitSample.x()*stretch.x()*spread+0.0,
                unitSample.y()*stretch.y()*spread+rise,unitSample.z()*stretch.z()*spread+0.0);
        }
    }

    public MistCloud {
        if (count < 1 || count > MAX_PUFFS || !Double.isFinite(radius) || radius < 0 || radius > 4) {
            throw new IllegalArgumentException("Cloud needs 1 to 32 puffs and a radius from 0 to 4 blocks");
        }
    }

    /** Stratified directions fill a volume; phase rotates and varies the layout per emission. */
    public OrbVector offset(int index, double phase) {
        if (index < 0 || index >= count || !Double.isFinite(phase)) {
            throw new IllegalArgumentException("Invalid cloud sample");
        }
        // Normalize phase before arithmetic so any finite caller input stays finite.
        phase -= Math.floor(phase);
        double y = 1 - 2 * (index + .5) / count;
        double angle = index * 2.399963229728653 + phase * Math.TAU;
        double horizontal = Math.sqrt(1 - y * y);
        double fraction = (index + 1) * .7548776662466927 + phase;
        double distance = radius * Math.cbrt(fraction - Math.floor(fraction));
        return new OrbVector(Math.cos(angle)*horizontal*distance,y*distance,Math.sin(angle)*horizontal*distance);
    }

    /** Gentle arrival, then a long dissolve instead of a solid glowing center. */
    public static float opacity(double progress) {
        return (float) (smooth(progress / .12) * smooth((1 - progress) / .85));
    }

    /** Size is relative to the authored half-width, with bounded expansion. */
    public static float scale(double progress) { return (float) (.65 + 1.1 * smooth(progress)); }

    private static double smooth(double value) {
        double t = Math.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
