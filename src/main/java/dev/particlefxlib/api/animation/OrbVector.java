package dev.particlefxlib.api.animation;

/** Small platform-independent vectors for deterministic cosmetic simulation. */
public record OrbVector(double x, double y, double z) {
    public static final OrbVector ZERO = new OrbVector(0,0,0);
    public OrbVector {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) throw new IllegalArgumentException("Nonfinite orb vector");
    }
    public OrbVector add(OrbVector v) { return new OrbVector(x+v.x,y+v.y,z+v.z); }
    public OrbVector subtract(OrbVector v) { return new OrbVector(x-v.x,y-v.y,z-v.z); }
    public OrbVector scale(double s) { return new OrbVector(x*s,y*s,z*s); }
    public double length() { return Math.sqrt(x*x+y*y+z*z); }
    public double dot(OrbVector other) { return x*other.x+y*other.y+z*other.z; }
    public OrbVector normalized() { double size=length();return size<1e-9 ? ZERO : scale(1/size); }
    public OrbVector limited(double maximum) { double size=length();return size>maximum ? scale(maximum/size) : this; }
    public OrbVector lerp(OrbVector end,double t) { return scale(1-t).add(end.scale(t)); }
    public OrbVector rotateX(double angle) { return new OrbVector(x,y*Math.cos(angle)-z*Math.sin(angle),y*Math.sin(angle)+z*Math.cos(angle)); }
    public OrbVector rotateY(double angle) { return new OrbVector(x*Math.cos(angle)+z*Math.sin(angle),y,-x*Math.sin(angle)+z*Math.cos(angle)); }
    public static OrbVector sphere(int index,int count) {
        double y=1-2*(Math.floorMod(index*37,count)+.5)/count, radius=Math.sqrt(1-y*y), angle=index*2.399963229728653;
        return new OrbVector(Math.cos(angle)*radius,y,Math.sin(angle)*radius);
    }
}
