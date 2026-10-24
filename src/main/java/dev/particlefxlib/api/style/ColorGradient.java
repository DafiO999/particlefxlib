package dev.particlefxlib.api.style;

import java.util.List;

/** Immutable RGB keyframes over normalized particle age. Alpha is controlled separately. */
public record ColorGradient(List<Keyframe> keyframes) {
    public record Keyframe(float time,int color) {
        public Keyframe {
            if(!Float.isFinite(time) || time<0 || time>1)throw new IllegalArgumentException("Color keyframe time must be 0 to 1");
            color&=0xFFFFFF;
        }
    }
    public ColorGradient {
        keyframes=List.copyOf(keyframes);
        if(keyframes.size()<2 || keyframes.size()>16 || keyframes.getFirst().time()!=0 || keyframes.getLast().time()!=1)
            throw new IllegalArgumentException("Gradients need 2 to 16 keyframes, starting at 0 and ending at 1");
        for(int i=1;i<keyframes.size();i++)if(keyframes.get(i).time()<=keyframes.get(i-1).time())
            throw new IllegalArgumentException("Color keyframe times must increase strictly");
    }
    public static Keyframe at(float time,int rgb) {return new Keyframe(time,rgb);}
    public static ColorGradient between(int start,int end) {return keyframes(at(0,start),at(1,end));}
    public static ColorGradient keyframes(Keyframe... keys) {return new ColorGradient(List.of(keys));}
    public int sample(float progress) {
        if(!Float.isFinite(progress))throw new IllegalArgumentException("Gradient progress must be finite");
        float t=Math.clamp(progress,0,1);
        for(int i=1;i<keyframes.size();i++)if(t<=keyframes.get(i).time()) {
            var a=keyframes.get(i-1);var b=keyframes.get(i);float u=(t-a.time())/(b.time()-a.time());int rgb=0;
            for(int shift=0;shift<=16;shift+=8)rgb|=Math.round((a.color()>>shift&255)*(1-u)+(b.color()>>shift&255)*u)<<shift;
            return rgb;
        }
        return keyframes.getLast().color();
    }
}
