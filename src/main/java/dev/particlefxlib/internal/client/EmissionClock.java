package dev.particlefxlib.internal.client;

/** Fractional emission, with discarded whole emissions preventing catch-up bursts. No game dependencies. */
public final class EmissionClock {
    private double fraction;
    public int tick(double perSecond,double quality,int maximum) {
        if(!Double.isFinite(perSecond) || perSecond<0 || perSecond>640 || !Double.isFinite(quality) || quality<0 || quality>1 || maximum<0)
            throw new IllegalArgumentException("Emission needs rate 0–640, quality 0–1 and a nonnegative maximum");
        if(quality==0) {reset();return 0;}
        fraction+=perSecond*quality/20;
        int due=(int)Math.floor(fraction+1e-9);fraction=Math.max(0,fraction-due);
        return Math.min(due,maximum);
    }
    public void reset() {fraction=0;}
    public static double distanceScale(double squaredDistance,double range,boolean scale) {
        if(squaredDistance>=range*range)return 0;
        if(!scale || squaredDistance<=range*range*.25)return 1;
        return Math.max(0,2-2*Math.sqrt(squaredDistance)/range);
    }
}
