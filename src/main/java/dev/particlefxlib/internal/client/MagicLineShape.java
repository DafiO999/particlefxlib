package dev.particlefxlib.internal.client;

import dev.particlefxlib.api.animation.OrbVector;
import dev.particlefxlib.api.animation.MagicLinePattern;
import dev.particlefxlib.api.style.MagicLineStyle;

/** Continuous analytic curves, shared by rendering and deterministic regression checks. */
public final class MagicLineShape {
    /** A bounded layout of current strands, flower contours and open ring arcs. */
    public static int paths(MagicLinePattern pattern,MagicLineStyle style) {
        return switch(pattern) {
            case WAVY -> style.strands();
            case FLOWER_FLOW -> style.strands()+3;
            case SPINNING_RINGS -> 3;
            case BLOOM_CURRENT -> style.strands()+6;
            case REFERENCE_VORTEX -> style.strands()+2;
        };
    }
    public static boolean closed(MagicLinePattern pattern,MagicLineStyle style,int path) {
        return (pattern==MagicLinePattern.FLOWER_FLOW || pattern==MagicLinePattern.BLOOM_CURRENT)
            && path>=style.strands() && path<style.strands()+3;
    }
    public static OrbVector point(MagicLinePattern pattern,MagicLineStyle style,int path,double u,double ticks) {
        if(pattern==MagicLinePattern.WAVY)return point(style,path,u,ticks);
        if(pattern==MagicLinePattern.SPINNING_RINGS)return ring(style,path,u,ticks,false);
        if(pattern==MagicLinePattern.REFERENCE_VORTEX)return vortex(style,path,u,ticks);
        if(path<style.strands())return current(style,path,u,ticks);
        if(path<style.strands()+3)return flower(style,path-style.strands(),u,ticks);
        return ring(style,path-style.strands()-3,u,ticks,true);
    }
    private static OrbVector vortex(MagicLineStyle s,int strand,double u,double ticks) {
        return ReferenceVortexShape.point(s,strand,u,ticks);
    }
    private static OrbVector flower(MagicLineStyle s,int contour,double u,double ticks) {
        double time=ticks*s.speed(),theta=u*Math.PI;
        double rotation=time*.009+contour*.045;
        // A five-petal rose closes once over PI; signed radius brings every petal through its luminous center.
        double radius=s.amplitude()*1.8*Math.cos(theta*5)*(1+contour*.035)
            *(1+.025*Math.sin(theta*10-time*.06+contour));
        double x=radius*Math.cos(theta+rotation)-s.length()*.28;
        double y=radius*Math.sin(theta+rotation);
        double z=s.amplitude()*(.08*Math.sin(theta*6-time*.025)+contour*.035);
        return new OrbVector(x,y,z);
    }
    private static OrbVector current(MagicLineStyle s,int strand,double u,double ticks) {
        double time=ticks*s.speed(),phase=strand*2.39996323+(s.seed()&65535)*.0001;
        double envelope=Math.sin(Math.PI*u);
        double turn=u*Math.TAU*1.3-time*.075+phase;
        double spread=s.amplitude()*(.13+.20*envelope);
        double curl=s.amplitude()*.4*Math.exp(-Math.pow((u-.12)/.18,2));
        double x=s.length()*(-.28+.87*u)+curl*Math.sin(u*14-time*.025);
        double y=s.amplitude()*(-.65*Math.sin(u*Math.TAU)+1.3*u
            +.18*envelope*Math.sin(u*11-time*.05+phase*.15))+Math.cos(turn)*spread;
        double z=Math.sin(turn)*spread+s.amplitude()*.10*Math.sin(u*9-time*.04+phase);
        return new OrbVector(x,y,z);
    }
    private static OrbVector ring(MagicLineStyle s,int ring,double u,double ticks,boolean aroundFlower) {
        double time=ticks*s.speed(),sign=ring%2==0 ? 1 : -1;
        double theta=u*Math.TAU*.88+time*(.033+ring*.009)*sign+ring*1.7;
        double radius=s.amplitude()*(1.65+ring*.22);
        double tilt=.35+ring*.48+.18*Math.sin(time*.017+ring);
        double yaw=time*.012*sign+ring*.65;
        var p=new OrbVector(Math.cos(theta)*radius,Math.sin(theta)*radius,0).rotateX(tilt).rotateY(yaw);
        return p.add(new OrbVector(aroundFlower ? -s.length()*.28 : 0,0,0));
    }
    public static OrbVector point(MagicLineStyle style,int strand,double u,double ticks) {
        double time=ticks*style.speed(),phase=strand*2.3999632297+(style.seed()&65535)*.0001;
        double curl=Math.exp(-Math.pow((u-.20)/.23,2))*style.amplitude()*1.35;
        double angle=u*Math.TAU*2.6-time*.018+.2*Math.sin(phase);
        double braid=u*Math.TAU*1.7-time*.055+phase;
        double spread=style.amplitude()*(.10+.25*Math.sin(Math.PI*u));
        double x=(u-.5)*style.length()+curl*.9*Math.sin(angle);
        double y=style.amplitude()*(.62*Math.sin(u*Math.TAU-.7)+.32*Math.sin(u*Math.PI*3-time*.035)
            +.9*(u-.5))+curl*Math.cos(angle)+Math.cos(braid)*spread
            +style.amplitude()*.13*Math.sin(u*9+phase-time*.02);
        double z=Math.sin(braid)*spread+style.amplitude()*.128*Math.sin(u*Math.TAU-time*.025+phase);
        return new OrbVector(x,y,z);
    }
    public static float fade(double age,int life) {
        double edge=Math.min(age,life-age)/Math.min(16,life*.25);
        double t=Math.clamp(edge,0,1);return (float)(t*t*(3-2*t));
    }
    private MagicLineShape() {}
}
