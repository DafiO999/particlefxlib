# Configurable mist clouds

Use the client API on Minecraft's client thread. Defaults are ready to use:

```java
Particles.cloud().color(0xBDA0E0).spawn(position);
```

Configure a builder once and reuse it for later events:

```java
var cloud = Particles.cloud()
    .color(0xBDA0E0)
    .size(2.4)           // Starting cloud spread: 2.4 blocks across.
    .puffSize(.55f)      // Each billow's half-width, before growth.
    .count(16)          // More puffs = denser cloud.
    .life(80)           // Four seconds at 20 ticks per second.
    .opacity(.4f)
    .growth(.7, 1.8)    // Billows grow from 70% to 180% size.
    .fade(.1, .6);      // Fade in over 10%, dissolve over 60% of lifetime.

int submitted = cloud.spawn(position);
cloud.spawn(anotherPosition);
```

`size` controls the diameter of the starting puff-center volume. `puffSize`
controls individual billows, so their soft edges and later growth extend beyond
that volume. A bigger cloud does not automatically add particles. `radius(r)`
is an alternative to `size(2 * r)`.

For low, stationary ground fog:

```java
var fog = Particles.cloud()
    .color(0x83CFC6).size(3).count(20).puffSize(.5f)
    .stretch(1, .15, 1)  // Flatten the starting volume and outward drift.
    .growth(1, 1)        // Keep the billows at a constant size.
    .spread(0).rise(0).gravity(0)
    .opacity(.3f).life(120);
fog.spawn(position);
```

All settings are optional:

| Setting | Meaning | Default / allowed range |
| --- | --- | --- |
| `size(diameter)` | Starting volume diameter, in blocks | 1.3 / 0–8 |
| `radius(radius)` | Alternative starting volume radius, in blocks | .65 / 0–4 |
| `puffSize(halfSize)` | Individual billow half-width, in blocks | .6 / positive, at most 1.5 |
| `count(puffs)` | Number of puffs submitted per cloud | 12 / 1–32 |
| `stretch(x, y, z)` | Ellipsoid factors for volume and outward drift; zero flattens an axis | 1, 1, 1 / each 0–4 |
| `color(rgb)` | Tint as `0xRRGGBB` | `0xFFF0DE` |
| `opacity(value)` | Opacity multiplier | .5 / 0–1 |
| `sharpness(value)` | Soft or crisp material profile | 1 / .25–4 |
| `blur(value)` | Same scale as the menu: smaller is sharper, larger is softer; alternative to sharpness | 1 / .25–4 |
| `pixelization(value)` | Material pixel size; named `Pixelization` presets or numeric strength | 0 (smooth) / 0–4 |
| `life(ticks)` | Lifetime; 20 ticks = one second | 60 / 1–1200 |
| `growth(start, end)` | Billow size multipliers; equal values keep size fixed, lower end values shrink | .65, 1.75 / each 0–3 |
| `fade(in, out)` | Fade durations as fractions of lifetime; zero disables that fade | .12, .85 / each 0–1 |
| `spread(speed)` | Initial outward velocity, in blocks per tick | .035 / 0–.25 |
| `rise(speed)` | Initial vertical velocity, in blocks per tick; negative values sink | .012 / −.25–.25 |
| `velocity(x, y, z)` | Extra velocity shared by all puffs; also accepts `Vec3` | 0, 0, 0 |
| `gravity(value)` | Native gravity; zero removes the default slight upward acceleration | −.0125 / finite |
| `friction(value)` | Velocity retained each tick; 1 keeps velocity, smaller values slow it | .94 / 0–1 |
| `colliding()` | Enable native block collision | Disabled |
| `seed(value)` | Repeatable cloud layout for repeated emissions | Random layout |

`rise`, `spread` and `velocity` set initial motion. Native gravity and friction
then act on it. Use `gravity(0).friction(1)` for unaccelerated, constant drift.
Stretch factors multiply the radius; puff growth multiplies `puffSize`.
Blur and sharpness control the same setting; the last call wins. Pixelization is
independent. For example, `.blur(1.5f).pixelization(Pixelization.MINECRAFT)` gives
soft edges with a Minecraft-like material grid. See the [appearance guide](pixelization.md).

Changing a builder affects only future spawns. Already-spawned particles retain
their own immutable appearance profile. A seed repeats puff positions and drift;
individual native shader material phases remain independent.

## Individual puffs and existing code

Existing `Particles.mist()`, `.cloud(position, count, radius)` and `.burst(...)`
calls retain their original defaults. Use `MistStyle` when configuring growth and
fades for individual puffs, bursts, or custom particle subclasses:

```java
var profile = MistStyle.DEFAULT.withGrowth(.5, 2).withFade(.05, .7);
var smoke = Particles.mist().color(0xA8A0BA).size(.35f).life(80)
    .velocity(new Vec3(0, .04, 0)).mistStyle(profile);
smoke.spawn(position); // Emit occasionally from a client tick, e.g. every four ticks.
```

Custom `SoftOrbParticle` subclasses can also call `mistStyle(profile)`. It only
affects mist materials. `MistStyle`, `MistCloud`, and `MistCloud.Motion` contain
immutable values and math that can be used on either logical side.

## Cost and lifecycle

`spawn` returns the number submitted, or zero for no world/providers, Minimal
particles, or positions beyond 32 blocks. The native engine may reject submissions
over its shared 256-orb limit. Decreased emits every other puff. Clouds use the
existing render batch and one quad per puff, with no extra textures or render
passes. Growth/fade profiles add no particles. Emit a cloud once per event rather
than every render frame; use occasional individual puffs for a continuous fume.

Native verification uses `-PparticleLibraryQa=true -PparticleLibraryQaScene=mist-options`
through the parent's isolated wrapper. It captures `particle-mist-options.png`
and reports `MIST OPTIONS QA PASS` after checking configurations, seeded reuse,
builder snapshots, expiry, particle settings, range and the shared cap.
