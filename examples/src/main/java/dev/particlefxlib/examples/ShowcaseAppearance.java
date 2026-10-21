package dev.particlefxlib.examples;

import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.ParticleAppearance;

/** Local preview controls. Blur is reciprocal sharpness: increasing it softens the material. */
public record ShowcaseAppearance(float blur,float pixelization) {
    public static final float MIN_BLUR=ParticleAppearance.MIN_BLUR;
    public static final float MAX_BLUR=ParticleAppearance.MAX_BLUR;
    public static final ShowcaseAppearance DEFAULT=new ShowcaseAppearance(1,0);

    public ShowcaseAppearance {
        ParticleAppearance.checkedBlur(blur);
        ParticleAppearance.checkedPixelization(pixelization);
    }

    /** Returns a copy with blur changed (0.25 to 4; 1 is original). */
    public ShowcaseAppearance withBlur(float blur) {return new ShowcaseAppearance(blur,pixelization);}
    /** Returns a copy with pixelization changed (0 to 4; 0 is smooth). */
    public ShowcaseAppearance withPixelization(float value) {return new ShowcaseAppearance(blur,value);}
    public OrbStyle apply(OrbStyle style) {return style.withBlur(blur).withPixelization(pixelization);}
}
