# Appearance over lifetime

Optional curves animate a particle from birth (0) to death (1). Existing effects
keep their original appearance until curves are supplied.

```java
Particles.orb(OrbStyle.GLOW).size(.2f).life(60)
    .colorOverLife(0x75E9E3, 0xF595C9)
    .sizeOverLife(.5f, 1.5f)
    .opacityOverLife(1, 0)
    .spawn(position);
```

Size values are **multipliers** of the authored half-size, each 0–4. Opacity
values are multipliers, each 0–1. Existing native fade, material opacity and mist
growth still apply. Colors are absolute `0xRRGGBB`; alpha is separate.

Use `FloatCurve` and `ColorGradient` for reusable definitions and keyframes:

```java
var curves = LifetimeCurves.DEFAULT
    .withSize(FloatCurve.keyframes(
        FloatCurve.at(0, .3f),
        FloatCurve.at(.3f, 1.5f),
        FloatCurve.at(1, .6f)).smoothed())
    .withOpacity(FloatCurve.linear(1, 0))
    .withColor(ColorGradient.keyframes(
        ColorGradient.at(0, 0x75E9E3),
        ColorGradient.at(.5f, 0xB79AEA),
        ColorGradient.at(1, 0xF595C9)));

Particles.cloud().curves(curves).spawn(position);
Particles.orb().curves(curves).emitter().follow(entity).start();
var effect = OrbEffects.vortex(0x75E9E3).withCurves(curves);
var layer = OrbEffect.Layer.of(OrbEffect.Role.SPARK, 12).curves(curves).build();
```

Import the curve types from `dev.particlefxlib.api.style`. Definitions are
immutable and safe on either logical side. Curves have 2–16 keyframes, strictly
increasing times, starting at 0 and ending at 1. `linear`, `smooth` and
`constant` are convenience factories for scalar curves. Sampling outside 0–1
clamps to the endpoints; non-finite arguments are rejected.

Native particles sample curves at interpolated render age, including their
continuous wakes. Timed effect layers sample their own phase-relative lifetime;
late network playback starts at the corresponding current age. Emitted tail
particles have their own lifetime. `withColor`, `withBlur`, `withSharpness` and
`withPixelization` preserve existing curves.

Curves change appearance only. They do not add particles, textures or render
passes, replace the simulation clock, or alter collision and motion. Per-frame
sampling allocates no curve objects. Authored color, size and alpha are restored
after rendering, so reusable definitions and particle tick logic stay intact.
