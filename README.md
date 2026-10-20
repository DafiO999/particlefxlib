# ParticleFXLib

Mod ID: `particlefxlib`. Java API: `dev.particlefxlib.api`. Maven coordinates:
`dev.particlefxlib:particlefxlib:0.1.1`.

A particle library for **Minecraft 1.21.1, NeoForge 21.1.256 and Java 21**.
It provides soft orbs, glows, rings, sparks, continuous trails and timed effects.
Witchcraft uses it, but the library works on its own.

Created by **BuildWithoutReason** and licensed under **MIT**. The
[CurseForge release folder](curseforge/publishing.md) contains the page copy,
shared project/mod icon, screenshots and release notes. Runnable animation source
is preserved in [examples](examples/README.md).

## Install

Run `./gradlew build` or `.\gradlew.bat build` in this directory. Put
`build/libs/particlefxlib-0.1.1.jar` in `mods/` on the client and server.

For another mod project, run `publishToMavenLocal`, add `mavenLocal()` to its
repositories and add this dependency:

```groovy
implementation 'dev.particlefxlib:particlefxlib:0.1.1'
```

Declare the runtime dependency in that mod's `neoforge.mods.toml` too:

```toml
[[dependencies.your_mod_id]]
modId="particlefxlib"
type="required"
versionRange="[0.1.1,0.2)"
ordering="AFTER"
side="BOTH"
```

Providers, shaders and listeners register automatically.

### Developing with only the main JAR

The main JAR is enough for compilation and runtime in a matching NeoForge/Java 21
development project. Put it in that project's `libs/` directory and add:

```groovy
implementation files('libs/particlefxlib-0.1.1.jar')
```

Keep the required runtime dependency declaration shown above. Uploading to
CurseForge does not publish the `dev.particlefxlib` Maven coordinates;
those coordinates work after publishing to a Maven repository (including local).

The main JAR contains callable `dev.particlefxlib.examples` classes and their
readable Java source/guide under `examples/`. The separate sources JAR is optional
and improves IDE source navigation, comments and debugging. It is not needed to
compile, run, or use the bundled example animations. The screenshot/observatory
fixture is development-only and does not run automatically for players.

## Spawn particles

Call client APIs on Minecraft's client thread, from client-only code. Positions
and velocities use world coordinates; sizes are half-widths in blocks and
lifetimes are ticks. Colors are `0xRRGGBB`.

```java
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import net.minecraft.world.phys.Vec3;

// Configure once and reuse at different positions.
var glow = Particles.orb(OrbStyle.GLOW)
    .color(0x85FFE6).size(.12f).life(30)
    .velocity(new Vec3(0, .03, 0)).trail(TrailStyle.WISP);
glow.spawn(new Vec3(0, 65, 0));

Particles.orb(OrbStyle.SPARK).color(0xFFC877).life(20)
    .gravity(.3f).colliding().burst(new Vec3(0, 65, 0), 24, .12);
```

`spawn` returns the particle, or `null` when unavailable or culled. `burst`
returns how many particles were submitted; the native engine may reject excess
particles. Builders also offer `opacity` and `friction` (0 to 1).

| Setting | Choices |
| --- | --- |
| Orb | `OrbStyle.DEFAULT`, `GLOW`, `RING`, `SPARK` |
| Trail | `TrailStyle.DEFAULT`, `WISP`, `RIBBON`, `NONE` |
| Custom trail | `new TrailStyle(ticks, widthMultiplier, opacity, taper)` |
| Custom appearance | `new OrbStyle(shape, opacity, trail)` |

Trail length is limited to 32 ticks. Higher taper values produce a fainter tail.
Use `style.withTrail(...)` or `style.withOpacity(...)` to derive an appearance
without changing the original. Continuous trails add geometry, not particles.

## Play effects

```java
import dev.particlefxlib.api.animation.OrbEffects;
import dev.particlefxlib.api.client.OrbAnimationEngine;

var effect = OrbEffects.vortex(0xBBAAFF); // Also orbit(color) and burst(color).
OrbAnimationEngine.play(effect, new Vec3(0, 65, 0));
```

Presets are silent, immutable and reusable. `withColor(rgb)` recolors a preset;
`toBuilder()` lets you append layers, change emitted trails or add sounds.
For your own effect, the default builder supplies the five animation phases:

```java
import dev.particlefxlib.api.animation.OrbEffect;

var effect = OrbEffect.builder()
    .layer(OrbEffect.Layer.of(OrbEffect.Role.RING, 12)
        .radius(1.5).size(.15f).color(0x85FFE6)
        .style(OrbStyle.SPARK.withTrail(TrailStyle.RIBBON)).build())
    .build();
```

`OrbTimeline.standard(gather, orbit, flight, collapse, burst)` changes durations.
Layers support phase, lifetime, tilt, spin, spring and burst tuning. `OrbEffect.Trail`
optionally emits extra particles from a layer; each layer's `OrbStyle` controls
its continuous wake. `OrbEffect.Sound` adds a sound at a phase and tick offset.

For networked effects, pass the same scene UUID and server start tick to the full
`play` overload on each client. It returns whether the scene was accepted.
`stop(uuid)` cancels one scene; `stopAll()` cancels all scenes. An optional
`PlaybackPolicy` supplies your mod's enablement, particle and sound budgets.

## Advanced use and compatibility

Existing `SoftOrbParticle.spawn` calls, subclass hooks, layer/trail constructors,
particle IDs and default visuals keep their behavior. Use `particle.style(style)`
to change an existing orb. `MoteParticles` provides transfers and recovery halos.

Entity renderers can pass a `TrailStyle` to `CastingOrbTrails.position` and an
`OrbStyle` to `CastingOrbMaterial.draw`. Call `position` first, then draw with the
renderer pose. The original overloads keep the original material and wake.
As of 0.1.1, `MoteParticles.transfer` and `glint` accept an optional final
`OrbStyle`, and `Recovery` accepts a fourth `OrbStyle` constructor argument.
This styles native transfer and recovery motion without copying its implementation.
Existing overloads still use `OrbStyle.DEFAULT` and retain their original motion.
For custom geometry, use `SoftSpellPaths` during `ParticleRenderEvent` and upload
your buffer before returning.

`api.animation` and `api.style` are safe on servers. `api.client` must only load
on clients. The library does not send packets or change gameplay.

Playback keeps its limits: two scenes, 192 active animation particles, a shared
256 native-orb cap and 32-block scene culling. Minimal disables animation playback
and the new spawning API; Decreased halves animation layers and burst counts.
The low-level spawning API retains its original behavior.

Build layout and native QA instructions are in [Development](docs/development.md).
