package dev.particlefxlib.internal.client;

import dev.particlefxlib.api.animation.OrbVector;
import dev.particlefxlib.api.style.MagicLineStyle;

/** Hand-traced image-space contours, converted into an animated world-space current. */
public final class ReferenceVortexShape {
    // x, y, half-width in the 166 x 152 reference. The capture pose is at tick 55.
    private static final double[][][] CURVES={
        {{62,73,1},{51,57,2},{30,54,3},{10,68,4},{4,93,5},{14,118,6},{36,129,7},
            {59,117,7},{75,97,8},{95,90,10},{113,88,10},{133,67,9},{147,47,10},{165,44,9},{174,29,1}},
        {{36,84,1},{25,77,2},{18,90,4},{24,109,5},{44,111,6},{65,99,7},
            {88,100,8},{112,91,8},{135,68,7},{150,49,7},{169,45,1}},
        {{74,83,.5},{58,105,1},{47,131,1.6},{29,137,1.2},{13,123,1.5},{3,101,1.4},
            {6,76,1.5},{18,56,2},{38,49,1.8},{58,57,1.2},{77,78,2},{97,81,2.5},
            {117,68,2},{134,42,2},{149,42,2},{166,37,.3}},
        {{30,49,.2},{56,30,.7},{80,25,.8},{98,16,1},{117,18,1},{131,30,1.1},{149,29,1.5},{158,39,1},{173,27,.1}},
        {{72,55,.2},{91,43,.8},{105,38,1.2},{120,39,1.2},{138,51,1.8},
            {152,50,2},{166,33,1.4},{165,15,.8},{154,5,.1}},
        {{12,97,.2},{30,94,1.5},{50,98,2.5},{72,88,3},{87,85,3.5},{100,92,3.2},
            {113,92,3},{125,79,2.5},{140,65,3},{153,48,2},{170,39,.2}},
        {{20,128,.2},{43,121,1},{58,109,1.6},{72,104,2},{96,108,2.5},{119,97,2},
            {135,80,2},{144,60,2.2},{162,52,1.6},{176,38,.1}},
        {{12,75,.1},{27,54,.7},{45,53,.9},{65,64,1},{83,65,1.5},{100,55,1.2},
            {119,36,1},{140,29,1.2},{157,35,.7},{171,19,.1}},
        {{102,94,.1},{116,82,.5},{124,61,.8},{134,52,1},{143,47,1.6},{157,51,1.2},
            {166,42,.8},{163,28,.7},{151,17,.5},{132,14,.1}}
    };

    private static int curve(MagicLineStyle style,int strand) {
        return strand>=style.strands() ? 7+(strand-style.strands())%2 : strand%7;
    }
    private static double sample(double[][] points,double u,int component) {
        double at=Math.clamp(u,0,1)*(points.length-1);
        int i=Math.min(points.length-2,(int)at);double t=at-i,t2=t*t,t3=t2*t;
        double a=points[Math.max(0,i-1)][component],b=points[i][component];
        double c=points[i+1][component],d=points[Math.min(points.length-1,i+2)][component];
        return .5*(2*b+(-a+c)*t+(2*a-5*b+4*c-d)*t2+(-a+3*b-3*c+d)*t3);
    }
    public static OrbVector point(MagicLineStyle style,int strand,double u,double ticks) {
        int which=curve(style,strand);var points=CURVES[which];
        double phase=which*1.7,motion=style.speed()==0 ? 0 : (ticks-55)*style.speed();
        double x=sample(points,u,0),y=sample(points,u,1);
        // Main bands stay smooth enough to carry their full width. Smaller eddies live in the shader.
        double ripple=which<2 ? .7 : 1.5;
        x+=ripple*(Math.sin(u*9+phase-motion*.045)-Math.sin(u*9+phase));
        y+=ripple*(Math.sin(u*11+phase-motion*.055)-Math.sin(u*11+phase));
        double z=motion==0 ? 0 : .10*style.amplitude()*Math.sin(u*8+phase)*Math.sin(motion*.018);
        double seed=((style.seed()-42)&65535)*.0001;
        x+=.7*Math.sin(seed);y+=.7*Math.sin(seed*1.3);
        return new OrbVector((x-83)*style.length()*1.15/166,(80-y)*style.amplitude()*6.74/152,z);
    }
    /** Base half-width follows the traced bright masses rather than a uniform cable. */
    public static double width(MagicLineStyle style,int strand,double u) {
        return Math.max(.05,sample(CURVES[curve(style,strand)],u,2))*8*1.15/166*(style.width()/.065);
    }
    private ReferenceVortexShape() {}
}
