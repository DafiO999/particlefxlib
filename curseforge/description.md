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

- **Six authored materials:** flowing orbs, lantern glows, hollow rings,
  forked sparks, layered mist and faceted motes.
- **Animated native sprites:** cinders, frost flakes, glowspores and rune shards.
- **Continuous trails:** wisps and broad ribbons with adjustable length, width,
  opacity, and taper. Trails are geometry, so each wake does not need a cloud of
  extra particles.
- **Physical animation:** spring attraction, damping, drag, spin, acceleration,
  and outward impulses, driven by a fixed simulation clock.
- **Timed compositions:** gather, orbit, flight, collapse, and burst phases, with
  reusable layers and optional sound cues.
- **Reusable emitters:** attach particles or clouds to entities and blocks, with
  pause/resume, automatic cleanup and optional lifetime color, size and opacity curves.
- **Optional server playback:** send registered effects to players and cancel
  playback from the server.
- **World-aware rendering:** soft effects use terrain depth and fog, with handling
  for Minecraft's separate translucent layers in Fabulous graphics.
- **Control where it matters:** scene cancellation, distance culling, Reduced and
  Minimal settings, and hooks for each mod's own particle and sound budgets.

## New in 0.1.5

Cinder, Frost Flake, Glowspore and Rune Shard use their own 16×16 animation frames
and movement. Flowing orbs, glows, rings, sparks, mist and quality motes have
hand-drawn pixel artwork, and wakes and currents use stepped bands.

Open `/particlefx` in a world, choose **Sprites**, then pick an **Attack Demo**.
**Play** runs the selected move and **Play All** tours Cinder Fan, Frost Volley,
Spore Bloom and Rune Break. The menu also has twelve full compositions,
nine simple material previews and five magic-line demos.

Compiled examples and readable Java sources ship in the mod JAR under
`dev.particlefxlib.examples`. Use them directly or adapt them under the
MIT license.

## For players and modpacks

Install ParticleFXLib when another mod asks for it. It is a **library**:
installing it by itself does not add items, blocks, spells, or world generation.
The showcase animations are development examples rather than automatic gameplay.

Choose the **Minecraft 1.21.1** build for **NeoForge 21.1.256+** and **Java 21**.
Use the separate **26.x** build for **26.1, 26.1.1, 26.1.2, 26.2 or 26.3**
with **Java 25**. Put the main JAR in the `mods` folder. For mods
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
observing clients for synchronized playback, or use the optional `NetworkEffects`
helpers to send and stop registered effects from the server.
`PlaybackPolicy` connects your preferences and budgets, while
`ParticleRenderEvent` lets custom paths share the library's soft rendering pass.
Tracked entity renderers can reuse the orb material and wake API too.

Animation definitions and style values are safe on either side. Spawning and
rendering APIs are client-only and must run on Minecraft's client thread. The
library keeps bounded playback: two simultaneous scenes, 192 animation particles,
and a shared native orb group capped at 256.

Declare `particlefxlib` as a required runtime dependency in your mod metadata.
The development coordinates are
`dev.particlefxlib:particlefxlib:0.1.5`; the included Gradle project
can publish to your local Maven repository. A public Maven repository is not
currently provided.

Play an attack visual between two world positions on the client thread:

```java
var effect = SpriteAttacks.play(SpriteAttacks.Attack.CINDER_FAN, origin, impact);
```

Materials use one fixed pixel-art look. Existing blur and pixelization calls
are accepted for compatibility.

## Credits and license

Created by **BuildWithoutReason**. Code, example animations, and original library
assets are released under the **MIT License**. Modpacks and other mods are welcome
to use the library under those terms.

The project icon is AI-generated branding artwork. The gallery images are
unedited in-game screenshots of the included example animations.
