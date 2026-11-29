package dev.particlefxlib.examples;

import dev.particlefxlib.api.animation.OrbVector;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import java.util.Objects;

/** Nine small public-API examples with three size and color samples each. */
public final class SimpleParticleCatalog {
    public static final int ROWS=3;
    public static final double COLUMN_GAP=3.2,ROW_GAP=2.2;
    private static final float[] SIZES={.22f,.4f,.65f};
    private static final int[] COLORS={0x75E9E3,0xC09AFF,0xFFD28A};

    public enum Variant {
        FLOWING("flowing","Flowing Orb","A turquoise pearl with a broken current curling around it."),
        GLOW("glow","Soft Glow","A warm lantern light with drifting flecks."),
        RING("ring","Hollow Ring","A hollow band with a traveling inlaid highlight."),
        SPARK("spark","Spark","A forked flash that breaks into flecks."),
        MIST("mist","Mist Puff","Translucent billows roll over each other at a fixed size."),
        WISP("wisp","Wisp Trail","A lit seed with a short, thin wake."),
        RIBBON("ribbon","Ribbon Trail","A flowing pearl with a wide, colored wake."),
        DRIFT("drift","Drifting Mote","A gently drifting seed that turns edge-on."),
        PULSE("pulse","Pulsing Glow","A lantern glow with a synchronized size pulse.");
        public final String id,title,description;
        Variant(String id,String title,String description) {this.id=id;this.title=title;this.description=description;}
    }

    public record Sample(OrbVector position,float size,float opacity) {}
    public static float size(int row) {checkRow(row);return SIZES[row];}
    public static int color(int row) {checkRow(row);return COLORS[row];}
    public static int materialSeed(Variant variant) {return 43789+Objects.requireNonNull(variant).ordinal()*97;}

    public static OrbStyle style(Variant variant,ShowcaseCatalog.Mode mode) {
        Objects.requireNonNull(mode,"mode");
        OrbStyle base=switch(Objects.requireNonNull(variant,"variant")) {
            case FLOWING -> OrbStyle.DEFAULT.withTrail(TrailStyle.NONE);
            case RING -> OrbStyle.RING;
            case SPARK -> OrbStyle.SPARK.withTrail(TrailStyle.NONE);
            case MIST -> OrbStyle.MIST;
            case WISP -> OrbStyle.MOTE;
            case RIBBON -> OrbStyle.DEFAULT.withTrail(TrailStyle.RIBBON);
            case DRIFT -> OrbStyle.MOTE.withTrail(TrailStyle.NONE);
            case GLOW, PULSE -> OrbStyle.GLOW.withTrail(TrailStyle.NONE);
        };
        return base.withSharpness(mode.sharpness);
    }

    /** Motion, size pulse and lifetime are shared by all columns. Only authored size/color changes by row. */
    public static Sample sample(Variant variant,int row,double age) {
        Objects.requireNonNull(variant,"variant");checkRow(row);
        if(!Double.isFinite(age))throw new IllegalArgumentException("Simple particle age must be finite");
        double time=age*Math.TAU/100,x=0,y=0,z=0;
        float size=size(row);
        if(variant==Variant.WISP || variant==Variant.RIBBON) {
            x=.55*Math.sin(time);y=.3*Math.cos(time);z=.1*Math.sin(time*.5);
        } else if(variant==Variant.DRIFT) {
            x=.25*Math.sin(time*.6);y=.22*Math.sin(time*.5);z=.08*Math.cos(time*.4);
        } else if(variant==Variant.PULSE)size*=.85f+.15f*(float)Math.sin(time);
        return new Sample(new OrbVector(x,(1-row)*ROW_GAP+y,z),size,ShowcaseCatalog.envelope(age));
    }

    private static void checkRow(int row) {if(row<0 || row>=ROWS)throw new IllegalArgumentException("Simple particle row must be 0 to 2");}
    private SimpleParticleCatalog() {}
}
