# ParticleFXLib

Mod ID: `particlefxlib`. Java API: `dev.particlefxlib.api`. Maven coordinates:
`dev.particlefxlib:particlefxlib:0.1.2`.

A particle library for **Minecraft 1.21.1, NeoForge 21.1.256 and Java 21**.
It provides soft orbs, glows, rings, sparks, continuous trails and timed effects.
Witchcraft uses it, but the library works on its own.

Created by **BuildWithoutReason** and licensed under **MIT**. The
[CurseForge release folder](curseforge/publishing.md) contains the page copy,
shared project/mod icon, screenshots and release notes. Runnable animation source
is preserved in [examples](examples/README.md).

## Install

Run `./gradlew build` or `.\gradlew.bat build` in this directory. Put
`build/libs/particlefxlib-0.1.2.jar` in `mods/` on the client and server.

For another mod project, run `publishToMavenLocal`, add `mavenLocal()` to its
repositories and add this dependency:

```groovy
implementation 'dev.particlefxlib:particlefxlib:0.1.2'
```

Declare the runtime dependency in that mod's `neoforge.mods.toml` too:

```toml
[[dependencies.your_mod_id]]
modId="particlefxlib"
type="required"
versionRange="[0.1.2,0.2)"
ordering="AFTER"
side="BOTH"
```

Providers, shaders and listeners register automatically.

### Developing with only the main JAR

The main JAR is enough for compilation and runtime in a matching NeoForge/Java 21
development project. Put it in that project's `libs/` directory and add:

```groovy
implementation files('libs/particlefxlib-0.1.2.jar')
```

Keep the required runtime dependency declaration shown above. Uploading to
CurseForge does not publish the `dev.particlefxlib` Maven coordinates;
those coordinates work after publishing to a Maven repository (including local).

The main JAR contains callable `dev.particlefxlib.examples` classes and their
readable Java source/guide under `examples/`. The separate sources JAR is optional
and improves IDE source navigation, comments and debugging. It is not needed to
compile, run, or use the bundled example animations. The screenshot/observatory
fixture is development-only and does not run automatically for players.

## Debug menu

The debug menu key is **unassigned by default**. Assign it under
**Options > Controls > Key Binds > ParticleFXLib**, or use `/particlefx` in a world
to open the vanilla-style menu. Animation selection and playback use its buttons.

Choose **Animations** for the **12 animations**, then **Compare**, **Soft 0.5**,
**Original 1**, or **Sharp 3**, then press **Play**. Compare is the default and
always places soft/original/sharp left to right, with identical motion, timing,
color, size, count and material seeds. The same four views work for every theme.
**Play All** tours all twelve using the selected view. **Stop** cancels the menu's
preview. There are no text labels over the animations.

The separate **Simple Particles** category has nine basic material/motion presets.
Its **Compare** view shows nine particles: soft/original/sharp across the columns,
and small cyan/medium violet/large gold down the rows. Single modes retain the
three size/color rows. See the [simple-particle guide](docs/simple-particles.md).

Look into open space before playing: every preview is centered 13 blocks along
your view. Previews run locally, need no operator permission or server support,
and respect particle settings, range and shared budgets. Starting another
preview replaces only the menu's previous one. Other mods' particles continue
normally. See the [complete showcase catalogue](docs/showcase-catalog.md).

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
| Mist | `OrbStyle.MIST` (soft billows, expanding size, long dissolve, no default trail) |
| Trail | `TrailStyle.DEFAULT`, `WISP`, `RIBBON`, `NONE` |
| Custom trail | `new TrailStyle(ticks, widthMultiplier, opacity, taper)` |
| Custom appearance | `new OrbStyle(shape, opacity, trail)` |

Trail length is limited to 32 ticks. Higher taper values produce a fainter tail.
Use `style.withTrail(...)` or `style.withOpacity(...)` to derive an appearance
without changing the original. Continuous trails add geometry, not particles.

## Optional sharpness

The current look remains the default: sharpness `1`. Values below `1` soften the
profile; values above `1` make edges and inner details crisper. The range is
`0.25` to `4` for both engine and local settings.

```java
import dev.particlefxlib.api.style.ParticleAppearance;

// Engine-wide multiplier, including already active particles and legacy calls.
ParticleAppearance.setSharpness(1.5f);
ParticleAppearance.setSharpness(1); // Restore the original engine setting.

// Different looks can coexist in the same render batch.
Particles.orb().sharpness(2).color(0x85FFE6).spawn(position);
Particles.mist().sharpness(.5f).color(0xBDA0E0).cloud(position);
OrbAnimationEngine.play(OrbEffects.vortex(0x85FFE6).withSharpness(2), position);

var crisp = OrbStyle.GLOW.withSharpness(2);
var softWake = TrailStyle.RIBBON.withSharpness(.5f);
```

Engine sharpness affects flowing orbs, glows, rings, sparks, mist, mote/recovery
particles, casting-orb materials, motion wakes and custom spell paths. Local
`OrbStyle` sharpness applies to the head and its wake; `TrailStyle` can further
adjust the wake. `SoftSpellPaths.path` and `trail` also accept an optional final
sharpness argument. Combined local wake factors are clamped to `0.25–4`, then
multiplied by the engine setting and clamped again to that range.
Local settings use compact logarithmic encoding (within 0.6%); the engine setting
is continuous. Existing constructors and overloads retain sharpness `1`.

The callable [Sharpness Bloom example](examples/README.md#sharpness-bloom-gif)
combines soft mist and crisp sparks with a live `0.5 → 3.5 → 0.5` sharpness sweep;
its guide includes a GIF captured from Minecraft and reproduction commands.

Sharpness changes only the material's alpha profile, before lifetime fading and
authored opacity. It preserves color, motion, timing and particle budgets, adds
no textures or render passes, and bypasses the contrast calculation at `1`.

## Mist, smoke and splashes

```java
// A whole cloud: sensible defaults, 12 gently drifting puffs lasting 60 ticks.
Particles.cloud().color(0x85CFC9).spawn(new Vec3(0, 65, 0));

// Configure once, then reuse. Cloud diameter and individual puff size are separate.
var cloud = Particles.cloud().color(0xBDA0E0).size(2.4).puffSize(.55f)
    .count(16).life(80).opacity(.4f).growth(.7, 1.8).fade(.1, .6);
cloud.spawn(new Vec3(0, 65, 0));

// Smoke/fumes: emit one puff occasionally from your client tick, e.g. every 4 ticks.
Particles.mist().color(0xA8A0BA).size(.4f).life(65)
    .velocity(new Vec3(0, .04, 0)).spawn(new Vec3(0, 65, 0));

// A quick mist splash; lower friction dissipates the outward motion sooner.
Particles.mist().color(0xE9A1BD).life(35).friction(.9f)
    .burst(new Vec3(0, 65, 0), 16, .065);
```

Mist grows from 65% to 175% of the authored half-size, fades in gently and
dissolves over its lifetime. The default has a slight upward acceleration;
`gravity(0)` removes it. `OrbStyle.MIST` also works with the existing orb APIs.
The material keeps the library's soft, lightly pearlescent tint without a bright
orb core. Both light colors and dark smoke colors are supported.

The cloud builder also exposes `stretch`, `spread`, `rise`, `velocity`, `gravity`,
`friction`, `sharpness`, collision and optional repeatable layout seeds. Existing
`Particles.mist().cloud(...)` calls keep their original behavior. Individual puffs
and bursts accept `.mistStyle(MistStyle.DEFAULT.withGrowth(1, 1))` for a fixed size
or a custom growth/fade profile. See [all cloud options and examples](docs/mist-clouds.md).

Clouds and mist bursts allow at most 32 puffs per call. Cloud radius is 0–4 blocks;
mist half-size is at most 1.5 blocks. `cloud` returns the number submitted to the
native engine, which may reject excess particles. Mist shares the existing
256-orb budget, 32-block distance culling and render batch; Decreased halves
cloud/burst emissions and Minimal suppresses all builder emissions. Each puff is one quad with four analytical
soft lobes, no extra textures, trails, ray marching or render passes by default.
Emit clouds once per event and smoke puffs on ticks, rather than each frame.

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
`SoftOrbVolumes.hemisphere` draws one smooth upper orb surface in the same pass.
Its base stays horizontal in world space; radius, tint, opacity and `OrbStyle`
sharpness are authored by the caller. It uses the existing glow shader and
terrain/cloud depth composition, without a new material or particle emitter.

`api.animation` and `api.style` are safe on servers. `api.client` must only load
on clients. The library does not send packets or change gameplay.

Playback keeps its limits: two scenes, 192 active animation particles, a shared
256 native-orb cap and 32-block scene culling. Minimal disables animation playback
and the new spawning API; Decreased halves animation layers and burst counts.
The low-level spawning API retains its original behavior.

Build layout and native QA instructions are in [Development](docs/development.md).
