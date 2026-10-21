package dev.particlefxlib.examples;

import dev.particlefxlib.api.animation.OrbVector;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import java.util.Objects;

/** Deterministic, server-safe definitions for twelve distinct showcases and three equal-motion looks. */
public final class ShowcaseCatalog {
    public static final int DURATION = 160, SLOT = 180, SEED = 43789, MAX_PARTICLES = 48;
    public static final double COMPARISON_SPACING = 6.4, PREVIEW_DISTANCE = 13;

    public enum Mode {
        SOFT("soft", "SOFT 0.5", .5f), NORMAL("normal", "ORIGINAL 1", 1), SHARP("sharp", "SHARP 3", 3);
        public final String id, label;
        public final float sharpness;
        Mode(String id, String label, float sharpness) { this.id=id; this.label=label; this.sharpness=sharpness; }
    }

    public enum Variant {
        ORBITS("orbits", "Orbital Rings", "Three tilted orbits: flowing pearls, glow and sparks.", 48, 0x69EED5, 0xFFCB89),
        HELIX("helix", "Aurora Weave", "Counter-rotating helices with continuous colored ribbons.", 40, 0x70F6D8, 0xC79AFF),
        VORTEX("vortex", "Arcane Vortex", "A twisting funnel pulls luminous currents into its core.", 40, 0x9B8BFF, 0x79E8F2),
        COMETS("comets", "Casting Comets", "Flowing projectile materials and curved native wakes.", 24, 0xFFD69A, 0xFF9BBE),
        RIPPLE("ripple", "Resonance", "Expanding ring profiles with drifting glints.", 20, 0x82DFFF, 0xC3A3FF),
        STARBURST("starburst", "Prismatic Release", "A three-dimensional starburst with colored spark trails.", 40, 0xFFC37B, 0xF79FD7),
        FOUNTAIN("fountain", "Starlight Fountain", "Staggered rising arcs, gravity-like falls and soft wakes.", 36, 0x75E9D4, 0xC7E8FF),
        FIREFLIES("fireflies", "Firefly Garden", "Independent wandering glows with a gentle twinkle.", 28, 0xD4F58B, 0x7EE3D9),
        NEBULA("nebula", "Nebula Bloom", "Billowing colored mist with a constellation of glints.", 24, 0xA690E5, 0x7AD9D4),
        SMOKE("smoke", "Wraith Fumes", "Rising, curling smoke with widening translucent billows.", 24, 0x799CA8, 0xB399D6),
        SPLASH("splash", "Alchemical Splash", "Colored mist droplets and sparks fan outward and fall.", 32, 0x86E3D1, 0xECA0CA),
        SIGIL("sigil", "Astral Convergence", "Twin particle spirals gather around a pulsing core with orbiting sparks.", 48, 0xB99AF7, 0xFFE1AB);

        public final String id, title, description;
        public final int count, from, to;
        Variant(String id, String title, String description, int count, int from, int to) {
            this.id=id; this.title=title; this.description=description; this.count=count; this.from=from; this.to=to;
        }
    }

    public record Sample(OrbVector position, float size, float opacity) {}

    /** Negative means that the finite tour has ended; every slot has an eight-second show and a one-second gap. */
    public static int tourIndex(int age) { return age < 0 || age >= Variant.values().length*SLOT ? -1 : age/SLOT; }

    public static float envelope(double age) { return (float)(smooth(age/18)*smooth((DURATION-age)/28)); }

    public static int materialSeed(Variant variant, int index, int seed) { return seed ^ (variant.ordinal()*4099+index*97); }

    public static OrbStyle style(Variant variant, int index, Mode mode) {
        Objects.requireNonNull(mode, "mode");
        check(variant,index,0);
        OrbStyle base = switch(variant) {
            case ORBITS -> index/16==0 ? OrbStyle.DEFAULT.withTrail(TrailStyle.WISP)
                : index/16==1 ? OrbStyle.GLOW.withTrail(TrailStyle.RIBBON) : OrbStyle.SPARK.withTrail(TrailStyle.WISP);
            case HELIX -> OrbStyle.GLOW.withTrail(TrailStyle.RIBBON);
            case VORTEX -> index%5==0 ? OrbStyle.DEFAULT : OrbStyle.GLOW.withTrail(TrailStyle.WISP);
            case COMETS -> OrbStyle.GLOW.withTrail(index%8==0 ? TrailStyle.RIBBON : TrailStyle.WISP);
            case RIPPLE -> index<4 ? OrbStyle.RING : OrbStyle.GLOW.withTrail(TrailStyle.NONE);
            case STARBURST -> OrbStyle.SPARK.withTrail(TrailStyle.RIBBON);
            case FOUNTAIN -> index%3==0 ? OrbStyle.SPARK : OrbStyle.GLOW.withTrail(TrailStyle.WISP);
            case FIREFLIES -> OrbStyle.GLOW.withTrail(TrailStyle.NONE);
            case NEBULA -> index<18 ? OrbStyle.MIST.withOpacity(.32f) : OrbStyle.SPARK.withTrail(TrailStyle.NONE);
            case SMOKE -> index<20 ? OrbStyle.MIST.withOpacity(.42f) : OrbStyle.GLOW.withTrail(TrailStyle.NONE);
            case SPLASH -> index<20 ? OrbStyle.MIST.withOpacity(.4f) : OrbStyle.SPARK;
            case SIGIL -> index<32 ? OrbStyle.GLOW.withTrail(TrailStyle.WISP)
                : index<42 ? OrbStyle.SPARK.withTrail(TrailStyle.WISP) : OrbStyle.DEFAULT.withTrail(TrailStyle.NONE);
        };
        return base.withSharpness(mode.sharpness);
    }

    public static int color(Variant variant, int index) {
        check(variant,index,0);
        float t=index/(float)(variant.count-1);
        int rgb=0;
        for(int shift=16;shift>=0;shift-=8) rgb|=Math.round((variant.from>>shift&255)*(1-t)+(variant.to>>shift&255)*t)<<shift;
        return rgb;
    }

    /** No sharpness parameter: every mode shares precisely the same positions, sizes, opacity and timing. */
    public static Sample sample(Variant variant, int index, double age, int seed) {
        check(variant,index,age);
        double time=age*Math.TAU/120, u=index/(double)variant.count, a=u*Math.TAU;
        double noise=Math.floorMod((long)seed*31+index*73,65521)/65521.;
        double grow=smooth(age/24), opacity=envelope(age), size=.14;
        OrbVector p;
        switch(variant) {
            case ORBITS -> {
                int band=index/16;
                double theta=index%16*Math.TAU/16+time*(band==1 ? -1 : 1), r=(1.15+band*.48)*grow;
                p=new OrbVector(Math.cos(theta)*r,Math.sin(theta)*r,0)
                    .rotateX(band==0 ? .35 : band==1 ? 1.05 : -.72).rotateY(.23*Math.sin(time));
                size=band==0 ? .19 : .14;
            }
            case HELIX -> {
                double t=(index%20)/19., theta=t*Math.TAU*1.6+(index/20)*Math.PI+time*(index/20==0 ? 1 : -1);
                p=new OrbVector(Math.cos(theta)*.95,(t-.5)*4.1,Math.sin(theta)*.95).scale(grow);
                size=.15;
            }
            case VORTEX -> {
                double t=index/(double)(variant.count-1), theta=a*2-time*1.6;
                double r=(.18+1.75*t)*grow;
                p=new OrbVector(Math.cos(theta)*r,(t-.5)*3.7,Math.sin(theta)*r*.6);
                size=.1+.12*(1-t);
            }
            case COMETS -> {
                double theta=index/8*Math.TAU/3+time-(index%8)*.12;
                p=new OrbVector(Math.cos(theta)*2.05,Math.sin(theta*2)*1.25,Math.sin(theta)*.65).scale(grow);
                size=index%8==0 ? .16 : .09;
                opacity*=1-(index%8)*.085;
            }
            case RIPPLE -> {
                if(index<4) {
                    double t=fract(age/75.+index/4.);
                    p=new OrbVector(0,0,index*.02);
                    size=.4+2.6*t;
                    opacity*=smooth(t/.12)*(1-t)*.8;
                } else {
                    double theta=(index-4)*Math.TAU/16+time*.3;
                    double r=(1.5+.3*Math.sin(time*2))*grow;
                    p=new OrbVector(Math.cos(theta)*r,Math.sin(theta)*r,0);
                    size=.09;
                }
            }
            case STARBURST -> {
                double t=smooth(age/95.);
                p=OrbVector.sphere(index+Math.floorMod(seed,31),variant.count).scale(.08+2.3*t)
                    .add(new OrbVector(0,-.35*t*t,0));
                size=.13+.09*noise;
            }
            case FOUNTAIN -> {
                double t=fract(age/65.+(index%6)/6.), lane=(index/6)*Math.TAU/6;
                double r=1.05*Math.sin(Math.PI*t);
                p=new OrbVector(Math.cos(lane)*r,-1.25+10*t*(1-t),Math.sin(lane)*r);
                size=.11+.045*Math.sin(Math.PI*t);
                opacity*=Math.pow(Math.sin(Math.PI*t),.6);
            }
            case FIREFLIES -> {
                p=new OrbVector(1.8*Math.sin(a+time*.33+noise),1.5*Math.sin(a*3+time*.57),.9*Math.cos(a*2-time*.41)).scale(grow);
                size=.09+.04*noise;
                opacity*=.4+.6*Math.pow(.5+.5*Math.sin(time*2.3+index),2);
            }
            case NEBULA -> {
                p=OrbVector.sphere(index+seed%17,variant.count).scale((index<18 ? 1.05 : 1.9)*grow)
                    .rotateY(time*.2).rotateX(.2*Math.sin(time*.7));
                size=index<18 ? .48+.12*noise : .12;
                opacity*=index<18 ? .8 : .4+.6*Math.pow(Math.sin(time+index),2);
            }
            case SMOKE -> {
                double t=fract(age/110.+index/24.);
                p=new OrbVector((.2+.5*t)*Math.sin(t*5+time*.3)+t*t*.45,-1.45+2.9*t,.3*Math.cos(a+time*.4));
                size=index<20 ? .27+.32*t : .07;
                opacity*=Math.pow(Math.sin(Math.PI*t),.9);
            }
            case SPLASH -> {
                double t=Math.clamp(age/90.,0,1);
                var direction=OrbVector.sphere(index+Math.floorMod(seed,31),variant.count);
                p=new OrbVector(direction.x()*2.15*t,-.7+1.7*Math.sin(Math.PI*t)+direction.y()*.4*t,direction.z()*1.3*t);
                size=index<20 ? .35+.12*t : .13;
                opacity*=smooth((145-age)/38);
            }
            case SIGIL -> {
                double pulse=.5+.5*Math.sin(time*1.8);
                if(index<32) {
                    double t=(index%16)/15., theta=t*Math.TAU*1.1+(index/16)*Math.PI-time*.85;
                    double r=(.28+1.65*t)*grow*(.88+.12*pulse);
                    p=new OrbVector(Math.cos(theta)*r,Math.sin(theta)*r,.3*Math.sin(theta*1.5+time)*grow);
                    size=.1+.065*(1-t);
                    opacity*=.65+.35*(1-t);
                } else if(index<42) {
                    double theta=(index-32)*Math.TAU/10+time*.45;
                    p=new OrbVector(Math.cos(theta)*2.05,Math.sin(theta)*1.95,.35*Math.cos(theta+time)).scale(grow);
                    size=.13;
                    opacity*=.65+.35*Math.pow(Math.sin(time+index),2);
                } else {
                    double theta=(index-42)*Math.TAU/6-time;
                    double r=(.1+.15*pulse)*grow;
                    p=new OrbVector(Math.cos(theta)*r,Math.sin(theta)*r,.1*Math.sin(theta+time));
                    size=.17+.06*pulse;
                }
            }
            default -> throw new AssertionError(variant);
        }
        return new Sample(p,(float)size,(float)Math.clamp(opacity,0,1));
    }

    private static void check(Variant variant,int index,double age) {
        Objects.requireNonNull(variant,"variant");
        if(index<0 || index>=variant.count || !Double.isFinite(age)) throw new IllegalArgumentException("Invalid showcase sample");
    }
    private static double fract(double value) {return value-Math.floor(value);}
    private static double smooth(double value) {double t=Math.clamp(value,0,1);return t*t*(3-2*t);}
    private ShowcaseCatalog() {}
}
