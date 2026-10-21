package dev.particlefxlib.api.animation;

/** Bounded cosmetic history. Causal cubic interpolation never changes gameplay positions. */
public final class OrbTrail {
    public static final int CAPACITY = 8;
    private final double[] points;
    private final int capacity;
    private int first, count;
    private int tick = Integer.MIN_VALUE;

    public OrbTrail() { this(CAPACITY); }

    /** Custom histories remain bounded; the default preserves the original eight samples. */
    public OrbTrail(int capacity) {
        if (capacity < 3 || capacity > 64) throw new IllegalArgumentException("Trail capacity must be 3 to 64");
        this.capacity = capacity;
        points = new double[capacity * 3];
    }

    public void update(int tick, OrbVector previous, OrbVector current) {
        if (this.tick == tick) return;
        update(tick,previous.x(),previous.y(),previous.z(),current.x(),current.y(),current.z());
    }

    /** Coordinate overload avoids temporary vectors when recording native particles or entities. */
    public void update(int tick,double previousX,double previousY,double previousZ,double x,double y,double z) {
        if (this.tick == tick) return;
        if(!Double.isFinite(previousX) || !Double.isFinite(previousY) || !Double.isFinite(previousZ)
            || !Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z))
            throw new IllegalArgumentException("Nonfinite trail position");
        double step=distance(x,y,z,previousX,previousY,previousZ);
        if (count == 0 || tick != this.tick + 1 || step > 8
                || distance(coordinate(count-1,0),coordinate(count-1,1),coordinate(count-1,2),previousX,previousY,previousZ) > 8) {
            first = count = 0;
            // Teleports must not draw a line across the world.
            if(step > 8)append(x,y,z);else append(previousX,previousY,previousZ);
        }
        append(x,y,z);
        this.tick = tick;
    }

    private static double distance(double x,double y,double z,double a,double b,double c) {
        double dx=x-a,dy=y-b,dz=z-c;
        if(!Double.isFinite(dx) || !Double.isFinite(dy) || !Double.isFinite(dz))
            throw new IllegalArgumentException("Nonfinite trail displacement");
        return Math.sqrt(dx*dx+dy*dy+dz*dz);
    }

    private void append(double x,double y,double z) {
        if (count == capacity) {
            if(++first==capacity)first=0;
            count--;
        }
        int index=first+count++;
        if(index>=capacity)index-=capacity;
        index*=3;points[index]=x;points[index+1]=y;points[index+2]=z;
    }

    private double coordinate(int index,int axis) {
        index+=first;if(index>=capacity)index-=capacity;
        return points[index*3+axis];
    }

    public int size() { return count; }

    public boolean hasMotion() {
        for(int i=Math.max(1,count-(capacity-2));i<count;i++) {
            double x=coordinate(i,0)-coordinate(i-1,0),y=coordinate(i,1)-coordinate(i-1,1),z=coordinate(i,2)-coordinate(i-1,2);
            if(x*x+y*y+z*z>1e-6)return true;
        }
        return false;
    }

    /** Zero is the visible head; positive values walk backward along its actual route. */
    public OrbVector sample(float partialTick, double ticksBehind) {
        if (count == 0) return OrbVector.ZERO;
        double position = Math.clamp(count - 2 + Math.clamp(partialTick, 0, 1) - ticksBehind, 0, count-1);
        int start = Math.min(count-2, (int)position);
        if (start < 0) return new OrbVector(coordinate(0,0),coordinate(0,1),coordinate(0,2));
        double t = position-start;
        // Shared endpoint tangents preserve velocity between ticks. Limit each axis
        // to its segment so stopping or changing direction cannot overshoot a wall.
        return new OrbVector(sampleAxis(start,0,t),sampleAxis(start,1,t),sampleAxis(start,2,t));
    }

    private double sampleAxis(int start,int component,double t) {
        double a=coordinate(start,component),b=coordinate(start+1,component);
        double before=start>0 ? coordinate(start-1,component) : a-(b-a);
        double earlier=start>1 ? coordinate(start-2,component) : before-(a-before);
        return axis(a,b,(a-earlier)*.5,(b-before)*.5,t);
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
