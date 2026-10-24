package dev.particlefxlib.api.style;

import java.util.List;
import java.util.Objects;

/** Immutable scalar keyframes over normalized particle age, from 0 (birth) to 1 (death). */
public final class FloatCurve {
    public record Keyframe(float time,float value) {
        public Keyframe {
            if(!Float.isFinite(time) || time<0 || time>1 || !Float.isFinite(value))
                throw new IllegalArgumentException("Curve keyframes need time 0 to 1 and a finite value");
        }
    }
    private final List<Keyframe> keys;
    private final boolean smooth;
    private FloatCurve(List<Keyframe> keys,boolean smooth) {
        this.keys=List.copyOf(keys);this.smooth=smooth;
        if(keys.size()<2 || keys.size()>16 || keys.getFirst().time()!=0 || keys.getLast().time()!=1)
            throw new IllegalArgumentException("Curves need 2 to 16 keyframes, starting at 0 and ending at 1");
        for(int i=1;i<keys.size();i++)if(keys.get(i).time()<=keys.get(i-1).time())
            throw new IllegalArgumentException("Curve keyframe times must increase strictly");
    }
    public static Keyframe at(float time,float value) {return new Keyframe(time,value);}
    public static FloatCurve constant(float value) {return linear(value,value);}
    public static FloatCurve linear(float start,float end) {return keyframes(at(0,start),at(1,end));}
    /** Smooth easing within each segment. */
    public static FloatCurve smooth(float start,float end) {return linear(start,end).smoothed();}
    public static FloatCurve keyframes(Keyframe... keys) {return new FloatCurve(List.of(keys),false);}
    public FloatCurve smoothed() {return new FloatCurve(keys,true);}
    public List<Keyframe> keyframes() {return keys;}
    public float sample(float progress) {
        if(!Float.isFinite(progress))throw new IllegalArgumentException("Curve progress must be finite");
        float t=Math.clamp(progress,0,1);
        for(int i=1;i<keys.size();i++)if(t<=keys.get(i).time()) {
            var a=keys.get(i-1);var b=keys.get(i);float u=(t-a.time())/(b.time()-a.time());
            if(smooth)u=u*u*(3-2*u);
            return (float)(a.value()+(b.value()-(double)a.value())*u);
        }
        return keys.getLast().value();
    }
    void requireRange(float min,float max,String setting) {
        for(var key:keys)if(key.value()<min || key.value()>max)
            throw new IllegalArgumentException(setting+" curve values must be between "+min+" and "+max);
    }
    @Override public boolean equals(Object o) {return o instanceof FloatCurve c && smooth==c.smooth && keys.equals(c.keys);}
    @Override public int hashCode() {return Objects.hash(keys,smooth);}
}
