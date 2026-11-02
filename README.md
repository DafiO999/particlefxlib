# ParticleFXLib

Mod ID: `particlefxlib`. Java API: `dev.particlefxlib.api`. Maven coordinates:
`dev.particlefxlib:particlefxlib:0.1.4`.

A particle library for **Minecraft 1.21.1, NeoForge 21.1.256 and Java 21**.
It provides soft orbs, glows, rings, sparks, continuous trails and timed effects.
Witchcraft uses it, but the library works on its own.

Created by **BuildWithoutReason** and licensed under **MIT**. The
[CurseForge release folder](curseforge/publishing.md) contains the page copy,
shared project/mod icon, screenshots and release notes. Runnable animation source
is preserved in [examples](examples/README.md).

## Install

Run `./gradlew build` or `.\gradlew.bat build` in this directory. Put
`build/libs/particlefxlib-0.1.4.jar` in `mods/` on the client and server.

For another mod project, run `publishToMavenLocal`, add `mavenLocal()` to its
repositories and add this dependency:

```groovy
implementation 'dev.particlefxlib:particlefxlib:0.1.4'
```

Declare the runtime dependency in that mod's `neoforge.mods.toml` too:

```toml
[[dependencies.your_mod_id]]
modId="particlefxlib"
type="required"
versionRange="[0.1.4,0.2)"
ordering="AFTER"
side="BOTH"
```

Providers, shaders and listeners register automatically.

### Developing with only the main JAR

The main JAR is enough for compilation and runtime in a matching NeoForge/Java 21
development project. Put it in that project's `libs/` directory and add:

```groovy
implementation files('libs/particlefxlib-0.1.4.jar')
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

Choose **Animations** for the **12 animations**, adjust **Blur** and **Pixel**,
then press **Play**. Blur ranges from **0.25** (sharp) to **4** (soft); **1** keeps
the original look. Pixel ranges from **0** (smooth) to **4** (very coarse).
Defaults are Blur **1**, Pixel **0**. The settings are remembered between previews
and apply to **Play All** too. **Stop** cancels the menu's preview. There are no
text labels over the animations, and global engine settings stay unchanged.

The separate **Simple Particles** category has nine basic material/motion presets.
Each shows three size/color rows: small cyan, medium violet and large gold, all
using the sliders. See the [simple-particle guide](docs/simple-particles.md).

**Experimental > Reference Vortex** recreates the reference's large cyan loop
feeding a broad, fluid current with a bright rising tip and detached wisps.
The category also includes **Flower Flow**, **Spinning Rings**, and the combined
**Bloom & Current**, alongside **Wavy magic lines**. These previews use continuous
anime-style cyan curves, moving highlights, pale cores, halos and drifting sparks.
They use the same local sliders; **Play All** tours all five.
See the [magic-line API and options](docs/magic-lines.md).

Look into open space before playing: every preview is centered 13 blocks along
your view. Previews run locally, need no operator permission or server support,
and respect particle settings, range and shared budgets. Starting another
preview replaces only the menu's previous one. Other mods' particles continue
normally. See the [complete showcase catalogue](docs/showcase-catalog.md).

## Spawn particles

For continuous smoke, auras and projectile exhaust, use an owned emitter:

```java
var smoke = Particles.mist().color(0xA8A0BA).life(50)
    .emitter().follow(entity).offset(0, 1, 0).particlesPerSecond(6).start();
```

Keep the handle for `pause()`, `resume()` and `stop()` calls from your mod's
lifecycle callbacks.

Emitters support fixed/block/entity sources, optional duration and position
spread, automatic cleanup, distance scaling and shared budgets. See the
[emitter guide](docs/emitters.md) for defaults and lifecycle behavior.
[Lifetime curves](docs/lifetime-curves.md) animate color, size and opacity for
particles, clouds and timed effects. [Optional multiplayer helpers](docs/networking.md)
send registered effects from the server without custom packet boilerplate.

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

Use **blur** to match the debug menu, or **sharpness** if that reads better for
your effect. Both control the same material profile; the last call wins.

| Option | Default | Range | Meaning |
| --- | ---: | --- | --- |
| `blur(value)` / `withBlur(value)` | 1 | .25–4 | Lower is sharper; higher is softer |
| `sharpness(value)` / `withSharpness(value)` | 1 | .25–4 | Lower is softer; higher is sharper |
| `pixelization(value)` / `withPixelization(value)` | 0 | 0–4 | Smooth at 0; larger values make bigger pixels |

For example, create a soft, Minecraft-like cloud without converting slider values:

```java
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.style.Pixelization;

Particles.cloud().color(0xBDA0E0).blur(1.5f)
    .pixelization(Pixelization.MINECRAFT).spawn(position);
```

Use builder methods for individual particles/clouds and immutable `with...`
methods for reusable styles/effects. These local options work independently for
different effects. Rendering calls belong in client-only code on the client thread.

The current look remains the default: sharpness `1`. Values below `1` soften the
profile; values above `1` make edges and inner details crisper. The range is
`0.25` to `4` for both engine and local settings.

```java
// Different looks can coexist in the same render batch.
Particles.orb().sharpness(2).color(0x85FFE6).spawn(position);
Particles.mist().sharpness(.5f).color(0xBDA0E0).cloud(position);
OrbAnimationEngine.play(OrbEffects.vortex(0x85FFE6).withSharpness(2), position);

var crisp = OrbStyle.GLOW.withSharpness(2);
var softWake = TrailStyle.RIBBON.withSharpness(.5f);
var softMist = OrbStyle.MIST.withBlur(2);
var softEffect = OrbEffects.vortex(0xBDA0E0).withBlur(2);
```

Only use `ParticleAppearance.setBlur(...)` or `setSharpness(...)` when you intend
to change the whole engine, including other mods' particles. These live settings
also affect existing particles. Set either to `1` to restore the original global
profile; local styles still apply.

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

## Optional pixelization

Add `.pixelization(1)` to a particle or cloud builder for a Minecraft-like
16-texel material. `0` preserves smooth rendering, `.5` is finer, and `2` is
coarser. Sharpness remains independent:

```java
Particles.cloud().pixelization(1).color(0xA98BDD).spawn(position);
Particles.orb().pixelization(1).sharpness(1.5f).spawn(position);
```

For readable presets, pass `Pixelization.SMOOTH`, `FINE`, `MINECRAFT`, `COARSE`,
or `VERY_COARSE` to the same methods. Intermediate numeric strengths also work.
`ParticleAppearance.setPixelization(...)` sets a live engine-wide minimum,
including other mods; `0` removes that override.

The [pixelization guide](docs/pixelization.md) covers styles, effects, trails and
the native experiment. The comparison below uses smooth, fine, standard and
coarse columns, with identical sizes, colors and seeds.

![Smooth, fine, standard and coarse particle materials in the observatory](docs/media/pixelization-materials.png)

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
`friction`, `blur` (or `sharpness`), `pixelization`, collision and optional repeatable layout seeds. Existing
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
`SoftSpellPaths.surface(vertices, eye, points, halfWidth, color, opacity)` draws
a joined light surface whose width stays horizontal in the world, with a soft
Gaussian cross-section and smooth endpoints. It is useful for flat mana rivers
and ground currents; `path` retains its camera-facing behavior. Half-width is in
blocks, opacity is 0–1, and the optional final local sharpness defaults to .65.
For example: `SoftSpellPaths.surface(vertices, eye, river, 2, 0x85EFFF, .4f)`.
`SoftOrbVolumes.hemisphere` draws one smooth upper orb surface in the same pass.
Its base stays horizontal in world space; radius, tint, opacity and `OrbStyle`
sharpness are authored by the caller. It uses the existing glow shader and
terrain/cloud depth composition, without a new material or particle emitter.
`paintedHemisphere` accepts a color function of the outward unit normal for
animated surface coloring. It retains the same world geometry, sharpness,
pixelization and depth/fog pass, while preserving the painted colors directly.

`api.animation` and `api.style` are safe on servers. `api.client` must only load
on clients. The library does not send packets or change gameplay.

Playback keeps its limits: two scenes, 192 active animation particles, a shared
256 native-orb cap and 32-block scene culling. Minimal disables animation playback
and the new spawning API; Decreased halves animation layers and burst counts.
The low-level spawning API retains its original behavior.

Build layout and native QA instructions are in [Development](docs/development.md).
