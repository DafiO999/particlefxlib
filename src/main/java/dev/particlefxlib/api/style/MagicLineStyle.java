package dev.particlefxlib.api.style;

/**
 * Immutable experimental ribbon settings. Distances are blocks and time is client ticks
 * (20 per second). Start with {@link #DEFAULT} and use named {@code with...} edits.
 */
public record MagicLineStyle(float length,float amplitude,float width,int strands,float speed,
                             int life,int color,float sharpness,float pixelization,long seed) {
    /** Eight-block cyan current, seven strands, .065-block half-width, lasting eight seconds. */
    public static final MagicLineStyle DEFAULT=new MagicLineStyle(8,1.25f,.065f,7,1,160,0x39DFFF,1,Pixelization.MINECRAFT,42);

    public MagicLineStyle {
        range("Length",length,1,16);range("Amplitude",amplitude,0,4);range("Width",width,.01f,.25f);
        range("Strands",strands,1,9);range("Speed",speed,0,4);range("Life",life,10,1200);
        if(color<0 || color>0xFFFFFF)throw new IllegalArgumentException("Color must be 0x000000..0xFFFFFF");
        ParticleAppearance.checkedSharpness(sharpness);ParticleAppearance.checkedPixelization(pixelization);
    }
    private static void range(String name,float value,float min,float max) {
        if(!Float.isFinite(value) || value<min || value>max)
            throw new IllegalArgumentException(name+" must be "+min+".."+max);
    }
    private MagicLineStyle copy(float l,float a,float w,int n,float s,int ticks,int rgb,float sharp,float pixel,long random) {
        return new MagicLineStyle(l,a,w,n,s,ticks,rgb,sharp,pixel,random);
    }
    /** End-to-end span, 1..16 blocks; curls can extend slightly past this span. Default 8. */
    public MagicLineStyle withLength(float value) {return copy(value,amplitude,width,strands,speed,life,color,sharpness,pixelization,seed);}
    /** Wave and curl radius scale, 0..4 blocks. Default 1.25. */
    public MagicLineStyle withAmplitude(float value) {return copy(length,value,width,strands,speed,life,color,sharpness,pixelization,seed);}
    /** Bright ribbon half-width, .01...25 blocks; the faint halo is wider. Default .065. */
    public MagicLineStyle withWidth(float value) {return copy(length,amplitude,value,strands,speed,life,color,sharpness,pixelization,seed);}
    /** 1..9 ribbons. Default 7; Decreased renders every other ribbon. */
    public MagicLineStyle withStrands(int value) {return copy(length,amplitude,width,value,speed,life,color,sharpness,pixelization,seed);}
    /** Animation multiplier, 0..4. Zero freezes the shape; lifetime still advances. Default 1. */
    public MagicLineStyle withSpeed(float value) {return copy(length,amplitude,width,strands,value,life,color,sharpness,pixelization,seed);}
    /** Total lifetime including smooth entrance/exit fades, 10..1200 ticks. Default 160. */
    public MagicLineStyle withLife(int value) {return copy(length,amplitude,width,strands,speed,value,color,sharpness,pixelization,seed);}
    /** Halo tint, 0x000000..0xFFFFFF. The fine core stays pale. Default 0x39DFFF. */
    public MagicLineStyle withColor(int value) {return copy(length,amplitude,width,strands,speed,life,value,sharpness,pixelization,seed);}
    /** Local sharpness .25..4, default 1. Last sharpness/blur setter wins. */
    public MagicLineStyle withSharpness(float value) {return copy(length,amplitude,width,strands,speed,life,color,value,pixelization,seed);}
    /** Local blur .25..4, matching the menu; reciprocal of sharpness. Last setter wins. */
    public MagicLineStyle withBlur(float value) {return withSharpness(1/ParticleAppearance.checkedBlur(value));}
    /** Stores a legacy grid value from 0 to 4. The ribbon uses its authored grid. */
    public MagicLineStyle withPixelization(float value) {return copy(length,amplitude,width,strands,speed,life,color,sharpness,value,seed);}
    /** Deterministic variation seed, any long. Default 42. */
    public MagicLineStyle withSeed(long value) {return copy(length,amplitude,width,strands,speed,life,color,sharpness,pixelization,value);}
}
