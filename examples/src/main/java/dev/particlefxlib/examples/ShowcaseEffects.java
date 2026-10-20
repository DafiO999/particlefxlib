package dev.particlefxlib.examples;

import dev.particlefxlib.api.animation.OrbEffect;
import dev.particlefxlib.api.animation.OrbTimeline;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import static dev.particlefxlib.api.animation.OrbEffect.Role.*;

/** Two complete, silent compositions. Call OrbAnimationEngine.play(effect, position) on the client. */
public final class ShowcaseEffects {
    public static final OrbEffect CELESTIAL_ENGINE = OrbEffect.builder(OrbTimeline.standard(24,100,1,20,60))
        .layer(OrbEffect.Layer.of(CORE,1).size(.62f).color(0xFFF5D5).style(OrbStyle.GLOW).build())
        .layer(OrbEffect.Layer.of(HALO,1).size(1.3f).color(0x78FFE3).style(OrbStyle.GLOW).build())
        .layer(OrbEffect.Layer.of(RING,40).radius(2.7).tilt(1.04).spin(.042,.0002)
            .size(.11f).color(0x65FFE1).style(OrbStyle.GLOW.withTrail(TrailStyle.WISP)).build())
        .layer(OrbEffect.Layer.of(RING,32).radius(3.15).tilt(-.82).spin(-.034,-.00015)
            .size(.12f).color(0xFFD279).style(OrbStyle.SPARK.withTrail(TrailStyle.WISP)).build())
        .layer(OrbEffect.Layer.of(RING,24).radius(2.05).tilt(.18).spin(.065,.0003)
            .size(.13f).color(0xBEA0FF).style(OrbStyle.GLOW.withTrail(TrailStyle.RIBBON)).build())
        .layer(OrbEffect.Layer.of(SATELLITE,6).radius(3.7).tilt(.7).spin(.085,.0004)
            .spring(.075,.28).size(.17f).color(0xE9FCFF)
            .style(OrbStyle.SPARK.withTrail(TrailStyle.RIBBON)).build())
        .layer(OrbEffect.Layer.of(CHARGE,12).radius(4.2).life(25).size(.08f).color(0x75FFFF).build())
        .build();

    public static final OrbEffect STELLAR_BLOOM = OrbEffect.builder(OrbTimeline.standard(20,30,1,14,80))
        .layer(OrbEffect.Layer.of(CORE,1).size(.72f).color(0xFFF0C9).life(65).style(OrbStyle.GLOW).build())
        .layer(OrbEffect.Layer.of(HALO,1).size(1.4f).color(0xFFA4D5).life(65).style(OrbStyle.GLOW).build())
        .layer(OrbEffect.Layer.of(RING,32).radius(2.3).tilt(.35).spin(.09,.001)
            .size(.1f).color(0xFFF1BA).life(65).style(OrbStyle.GLOW).build())
        .build();

    private ShowcaseEffects() {}
}
