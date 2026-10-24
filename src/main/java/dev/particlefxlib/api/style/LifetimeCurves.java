package dev.particlefxlib.api.style;

/** Optional immutable lifetime appearance. Size/opacity multiply authored values; color replaces RGB. */
public record LifetimeCurves(FloatCurve size,FloatCurve opacity,ColorGradient color) {
    public static final LifetimeCurves DEFAULT=new LifetimeCurves(null,null,null);
    public LifetimeCurves {
        if(size!=null)size.requireRange(0,4,"Size multiplier");
        if(opacity!=null)opacity.requireRange(0,1,"Opacity multiplier");
    }
    public LifetimeCurves withSize(FloatCurve value) {return new LifetimeCurves(java.util.Objects.requireNonNull(value),opacity,color);}
    public LifetimeCurves withOpacity(FloatCurve value) {return new LifetimeCurves(size,java.util.Objects.requireNonNull(value),color);}
    public LifetimeCurves withColor(ColorGradient value) {return new LifetimeCurves(size,opacity,java.util.Objects.requireNonNull(value));}
    public boolean enabled() {return size!=null || opacity!=null || color!=null;}
    public float sizeScale(float age) {return size==null ? 1 : size.sample(age);}
    public float opacityScale(float age) {return opacity==null ? 1 : opacity.sample(age);}
}
