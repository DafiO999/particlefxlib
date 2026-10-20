package dev.particlefxlib.api.animation;

/** Seeded, turbulent orb routes fill a widening three-dimensional cone. */
public final class FlameCone {
    public static final int DIRECTIONS=7;

    /** Local coordinates are sideways, upwards, forwards; time is in loaded ticks. */
    public static OrbVector point(int lane,double progress,double time,double length,double seed) {
        double t=Math.clamp(progress,0,1);
        if(t==0 || length<=0)return OrbVector.ZERO;
        double angle=lane*Math.TAU/DIRECTIONS+seed*1.7+.18*Math.sin(t*8-time*.20+seed);
        double radial=Math.sqrt(.08+.92*(.5+.5*Math.sin(seed*2.31+lane*.73)));
        double radius=Math.min(2.35,length*.26)*t;
        double flutter=smooth(t/.12);
        double chaosX=Math.sin(t*19-time*.31+seed*1.7)+.4*Math.sin(t*31+time*.21+seed);
        double chaosY=Math.sin(t*17-time*.38+seed)+.45*Math.sin(t*29+time*.23+seed*2.1);
        double x=Math.cos(angle)*radial+flutter*.14*chaosX;
        double y=Math.sin(angle)*radial+flutter*.14*chaosY;
        double bound=Math.max(1,Math.hypot(x,y));
        return new OrbVector(radius*x/bound,radius*y/bound,length*t);
    }
    public static double speed(double seed,double progress) {
        return .70+.35*(.5+.5*Math.sin(seed*1.37))+.25*Math.clamp(progress,0,1);
    }
    public static float opacity(double progress) {
        double t=Math.clamp(progress,0,1);
        return (float)(smooth(t/.035)*smooth((1-t)/.12));
    }
    private static double smooth(double value) { double t=Math.clamp(value,0,1);return t*t*(3-2*t); }
    private FlameCone() {}
}
