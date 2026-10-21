package dev.particlefxlib.api.style;

/** Immutable mist growth and lifetime fading. Safe on either logical side. */
public record MistStyle(double startScale,double endScale,double fadeIn,double fadeOut) {
    /** Original mist profile: 65% to 175% size, gentle arrival and long dissolve. */
    public static final MistStyle DEFAULT=new MistStyle(.65,1.75,.12,.85);

    public MistStyle {
        if(!Double.isFinite(startScale) || !Double.isFinite(endScale) || startScale<0 || endScale<0
            || startScale>3 || endScale>3)throw new IllegalArgumentException("Mist growth scales must be 0 to 3");
        if(!Double.isFinite(fadeIn) || !Double.isFinite(fadeOut) || fadeIn<0 || fadeOut<0 || fadeIn>1 || fadeOut>1)
            throw new IllegalArgumentException("Mist fade durations must be fractions from 0 to 1");
    }

    /** Multipliers of the authored puff half-size. Equal values keep size constant; lower end values shrink. */
    public MistStyle withGrowth(double start,double end) {return new MistStyle(start,end,fadeIn,fadeOut);}
    /** Fractions of lifetime, e.g. .1/.4 means 10% arrival and 40% dissolve. Zero disables that fade. */
    public MistStyle withFade(double in,double out) {return new MistStyle(startScale,endScale,in,out);}

    public float scale(double progress) {return (float)(startScale+(endScale-startScale)*smooth(progress));}
    public float opacity(double progress) {
        if(!Double.isFinite(progress) || progress<0 || progress>=1)return 0;
        return (float)((fadeIn==0 ? 1 : smooth(progress/fadeIn))*(fadeOut==0 ? 1 : smooth((1-progress)/fadeOut)));
    }

    private static double smooth(double value) {
        if(Double.isNaN(value))throw new IllegalArgumentException("Mist progress must not be NaN");
        double t=Math.clamp(value,0,1);return t*t*(3-2*t);
    }
}
