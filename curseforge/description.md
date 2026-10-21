# ParticleFXLib

![ParticleFXLib: animated Celestial Engine, Aurora Helix and Stellar Bloom in the observatory](media/showcase-banner.gif)

**Small lights. Big possibilities.**

Turn a handful of particles into a miniature solar system, a twisting aurora, or a
burst of starlight. ParticleFXLib is a reusable effects library that gives
mod developers the tools to build expressive animations with smooth motion,
soft light, and continuous trails.

## Effects with a sense of motion

Particles should feel like they belong in the world. Give an orb momentum, pull
it into an orbit, let a ribbon follow its path, then send it scattering into sparks.
Compose the result with reusable styles and timed phases instead of building a
new renderer for every effect.

- **Five appearances:** flowing orbs, soft glows, hollow rings, sharp sparks,
  and billowing colored mist.
- **Adjustable sharpness:** keep the original soft profile, soften it further,
  or sharpen particles, casting surfaces and wakes for a crisper look.
- **Continuous trails:** wisps and broad ribbons with adjustable length, width,
  opacity, and taper. Trails are geometry, so each wake does not need a cloud of
  extra particles.
- **Physical animation:** spring attraction, damping, drag, spin, acceleration,
  and outward impulses, driven by a fixed simulation clock.
- **Timed compositions:** gather, orbit, flight, collapse, and burst phases, with
  reusable layers and optional sound cues.
- **World-aware rendering:** soft effects use terrain depth and fog, with handling
  for Minecraft's separate translucent layers in Fabulous graphics.
- **Control where it matters:** scene cancellation, distance culling, Reduced and
  Minimal settings, and hooks for each mod's own particle and sound budgets.

## A little inspiration

New in **0.1.2**: configurable colored mist and fog, adjustable sharpness, and
side-by-side examples that keep the same motion and colors across profiles.

![Colored clouds, violet ground fog and rising fumes in the observatory](screenshots/04-colored-mist.png)

![The same orbital animation with Soft 0.5, Original 1 and Sharp 3, from left to right](screenshots/05-sharpness-comparison.png)

![Soft violet mist, teal beads, rings and crisp sparks in one composition](screenshots/06-sharpness-bloom.png)

The looping banner animates the same three scenes as the gallery: Celestial
Engine, Aurora Helix and Stellar Bloom. Every panel keeps the observatory, pool,
arch and pillars visible, with staggered loops and no text overlays. Use `/particlefx`
in a world to try all twelve debug showcases and their soft/original/sharp comparisons.
The debug menu key is unassigned by default and can be assigned in Controls.

The gallery shows three example animations rendered in Minecraft with the library:

**Celestial Engine** — turquoise and gold orbital bands wind around a pearl core,
while smaller lights leave delicate wakes through the rings.

**Aurora Helix** — three ribbons of light spiral upward, blending mint, violet,
and warm pink into a moving sculpture above an observatory pool.

**Stellar Bloom** — a gathered core opens into a colorful sphere of sparks and an
expanding ring of light.

These are real in-game captures. The animations and the Minecraft observatory are
examples, not structures or spells automatically added to a survival world. Their
compiled classes and readable Java source are included in the main mod JAR, so
developers can call them directly or study and adapt them under the MIT license.
The separate sources JAR and examples download are optional conveniences.

## For players and modpacks

Install ParticleFXLib when another mod asks for it. It is a **library**:
installing it by itself does not add items, blocks, spells, or world generation.
The showcase animations are development examples rather than automatic gameplay.

This release supports **Minecraft 1.21.1**, **NeoForge 21.1.256 or newer within
the 1.21.1 line**, and **Java 21**. Put the main JAR in the `mods` folder. For mods
that require the library on both sides, install it on the client and server and
follow that mod's installation instructions. Fabric and Forge builds are not
included in this release.

## For mod developers

The client API starts with a reusable builder:

```java
var glow = Particles.orb(OrbStyle.GLOW)
    .color(0x85FFE6).size(.12f).life(30)
    .velocity(new Vec3(0, .03, 0))
    .trail(TrailStyle.WISP);
glow.spawn(position);
```

Use `OrbEffects.orbit`, `vortex`, or `burst` for a quick starting point, or author
your own `OrbEffect` layers. Supply the same scene UUID and server start tick to
observing clients for synchronized playback; your mod owns the networking.
`PlaybackPolicy` connects your preferences and budgets, while
`ParticleRenderEvent` lets custom paths share the library's soft rendering pass.
Tracked entity renderers can reuse the orb material and wake API too.

Animation definitions and style values are safe on either side. Spawning and
rendering APIs are client-only and must run on Minecraft's client thread. The
library keeps bounded playback: two simultaneous scenes, 192 animation particles,
and a shared native orb group capped at 256.

Declare `particlefxlib` as a required runtime dependency in your mod metadata.
The development coordinates are
`dev.particlefxlib:particlefxlib:0.1.0`; the included Gradle project
can publish to your local Maven repository. A public Maven repository is not
currently provided.

## Credits and license

Created by **BuildWithoutReason**. Code, example animations, and original library
assets are released under the **MIT License**. Modpacks and other mods are welcome
to use the library under those terms.

The project icon is AI-generated branding artwork. All three gallery images are
unedited in-game screenshots of the included example animations.
