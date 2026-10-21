package dev.particlefxlib.api.animation;

/** Frozen pre-optimization implementation for differential tests and the opt-in benchmark. */
final class ReferenceOrbTrail {
    public static final int CAPACITY = 8;
    private final OrbVector[] points;
    private int count;
    private int tick = Integer.MIN_VALUE;

    public ReferenceOrbTrail() { this(CAPACITY); }

    /** Custom histories remain bounded; the default preserves the original eight samples. */
    public ReferenceOrbTrail(int capacity) {
        if (capacity < 3 || capacity > 64) throw new IllegalArgumentException("Trail capacity must be 3 to 64");
        points = new OrbVector[capacity];
    }

    public void update(int tick, OrbVector previous, OrbVector current) {
        if (this.tick == tick) return;
        if (count == 0 || tick != this.tick + 1 || current.subtract(previous).length() > 8
                || points[count-1].subtract(previous).length() > 8) {
            count = 0;
            // Teleports must not draw a line across the world.
            append(current.subtract(previous).length() > 8 ? current : previous);
        }
        append(current);
        this.tick = tick;
    }

    private void append(OrbVector point) {
        if (count == points.length) {
            System.arraycopy(points, 1, points, 0, points.length - 1);
            count--;
        }
        points[count++] = point;
    }

    public int size() { return count; }

    public boolean hasMotion() {
        for(int i=Math.max(1,count-(points.length-2));i<count;i++) {
            var a=points[i-1];var b=points[i];
            double x=b.x()-a.x(),y=b.y()-a.y(),z=b.z()-a.z();
            if(x*x+y*y+z*z>1e-6)return true;
        }
        return false;
    }

    /** Zero is the visible head; positive values walk backward along its actual route. */
    public OrbVector sample(float partialTick, double ticksBehind) {
        if (count == 0) return OrbVector.ZERO;
        double position = Math.clamp(count - 2 + Math.clamp(partialTick, 0, 1) - ticksBehind, 0, count-1);
        int start = Math.min(count-2, (int)position);
        if (start < 0) return points[0];
        double t = position-start;
        var a = points[start]; var b = points[start+1];
        var before = start > 0 ? points[start-1] : a.subtract(b.subtract(a));
        var earlier = start > 1 ? points[start-2] : before.subtract(a.subtract(before));
        // Shared endpoint tangents preserve velocity between ticks. Limit each axis
        // to its segment so stopping or changing direction cannot overshoot a wall.
        return new OrbVector(axis(a.x(),b.x(),(a.x()-earlier.x())*.5,(b.x()-before.x())*.5,t),
            axis(a.y(),b.y(),(a.y()-earlier.y())*.5,(b.y()-before.y())*.5,t),
            axis(a.z(),b.z(),(a.z()-earlier.z())*.5,(b.z()-before.z())*.5,t));
    }

    private static double axis(double a, double b, double first, double second, double t) {
        double delta = b-a;
        if (Math.abs(delta) < 1e-9) return a;
        first = Math.clamp(first/delta,0,3)*delta;
        second = Math.clamp(second/delta,0,3)*delta;
        double t2=t*t, t3=t2*t;
        return Math.clamp((2*t3-3*t2+1)*a+(t3-2*t2+t)*first+(-2*t3+3*t2)*b+(t3-t2)*second,
            Math.min(a,b),Math.max(a,b));
    }
}
