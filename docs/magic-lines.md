# Experimental magic lines

In a world, run `/particlefx`, choose **Experimental**, then press **Play**.
**Reference Vortex** is selected initially. Each preview lasts eight seconds,
with cyan ribbons, pale cores, soft halos, tapered tips and drifting sparks.
**Blur** and **Pixel** affect only this preview. **Play All** tours all five
presets once, with a short gap between them. **Stop** cancels the menu's preview
or tour.

| Debug option | Builder selection | Appearance |
| --- | --- | --- |
| Reference Vortex | `referenceVortex()` | Large hollow cyan loop feeding a broad, turbulent current with a bright rising tip and detached wisps |
| Wavy magic lines | `pattern(MagicLinePattern.WAVY)` | Original curling ribbon current |
| Flower Flow | `flowerFlow()` | Five rounded petals with moving highlights and a trailing current |
| Spinning Rings | `spinningRings()` | Three inclined rings with rotating gaps and highlights |
| Bloom & Current | `bloomCurrent()` | Reference-inspired flower, flowing current and counter-rotating rings together |

Reference Vortex uses a dedicated fluid material: moving white-cyan streaks,
irregular translucent edges, a broad body and scattered sparks. Its material
time is local, so `speed(0)` freezes the shader flow as well as the geometry.
Its open curl, crossing currents and detached wisps follow hand-traced contours
from the reference image. Stroke thickness varies along those contours;
`width(...)` scales that thickness, independently of the current's length.
The other new presets move highlights along the curves and use wider cyan halos.
Ring gaps and tilted planes rotate so that the spin remains visible. Petals
form closed contours with a continuous join. The original Wavy preset keeps
its previous appearance; the default API call still selects it.

## Client API

Call spawn and handle methods on the client thread. The shortest call is:

```java
import dev.particlefxlib.api.client.MagicLines;

var magic = MagicLines.spawn(center); // Vec3 world-space center
// Optional early cancellation, e.g. when a cast ends:
magic.close();
```

The reference image's loop and rising current use this short call:

```java
var vortex = MagicLines.builder().referenceVortex().spawn(center);
```

The other presets remain available:

```java
var bloom = MagicLines.builder().bloomCurrent().spawn(center);
var flower = MagicLines.builder().flowerFlow().spawn(otherCenter);
var rings = MagicLines.builder().spinningRings().speed(1.4f).spawn(ringCenter);
```

Reusable builders snapshot their settings at each spawn:

```java
import dev.particlefxlib.api.client.Particles;

var ribbon = Particles.magicLines().bloomCurrent()
    .color(0x39DFFF).length(8).amplitude(1.25f)
    .width(.065f).strands(7).speed(1).life(160)
    .blur(1).pixelization(0).seed(42);
var first = ribbon.spawn(center);
var second = ribbon.color(0xC78AFF).spawn(otherCenter);
// first keeps its cyan tint. Both expire automatically.
```

For reusable immutable definitions, use `MagicLineStyle.DEFAULT.withColor(...)`
and pass the result to `MagicLines.builder().style(definition).spawn(center)`.
`handle.style()` and `handle.pattern()` return the captured settings and geometry;
`handle.isPlaying()` reports
whether admission succeeded and the effect is still active. An inactive handle
is safe to close. Builder edits do not modify earlier handles or definitions.

| Setting | Default | Range / units |
| --- | --- | --- |
| `pattern` | `MagicLinePattern.WAVY` | Five named presets above; selection preserves style settings |
| `length` | 8 | 1..16 blocks along the flow axis; curls can extend beyond this |
| `amplitude` | 1.25 | 0..4 blocks; wave, petal and ring radius scale |
| `width` | .065 | .01..0.25 blocks, base bright ribbon half-width; halos and pulses are wider |
| `strands` | 7 | 1..9 current ribbons; flowers add three contours, rings add three arcs, Reference Vortex adds two wisps |
| `speed` | 1 | 0..4 multiplier; 0 freezes the shape and disables sparks |
| `life` | 160 | 10..1200 ticks, including fades; 20 ticks = one second |
| `color` | `0x39DFFF` | `0x000000`..`0xFFFFFF`; pale cores retain their light tint |
| `sharpness` / `blur` | 1 | .25..4; reciprocal scales, last setter wins |
| `pixelization` | 0 | 0..4; 0 is smooth, same scale as the menu |
| `seed` | 42 | Any long; deterministic strand variation |
| `direction` | Across player's view | Any finite nonzero `Vec3`, normalized at spawn |

The axis stays fixed in world space after spawning. A vertical axis is supported.
Local appearance settings leave engine-wide settings unchanged. Like other
library effects, engine-wide appearance multipliers can still affect rendering.

## Lifecycle and cost

This option is experimental and opt-in; existing materials and previews keep
their visuals. Ribbons use joined geometry in the existing depth-aware soft
compositor, so blocks occlude them. Segments do not allocate native particles.
Only the sparse sparks use the existing shared particle budget.

At most four ribbon effects can run at once. **Decreased** renders every other
strand with fewer curve samples. **Minimal** disables the effect. Missing world,
player or shader resources, a full ribbon budget, or a center farther than 32
blocks from the player returns an inactive handle. World changes, leaving the
32-block range and Minimal cancel active effects and their owned sparks. Pausing
pauses lifetime. `close()` is immediate, scoped and safe to repeat.

## Verification

Run the native unit suite and JAR-only consumer check with
`particlefxlib/gradlew.bat -p particlefxlib test compileJarConsumerJava`.
Graphical verification in this workspace must use the isolated wrapper:

```powershell
.\tools\minecraft-qa.ps1 start
.\tools\minecraft-qa.ps1 launch -ArgumentList @('runClient','-p','particlefxlib','-PparticleShowcase=true','-PparticleShowcaseScene=magic-lines')
```

The fixture exercises the real menu buttons, captures
`particle-magic-lines-menu.png`, `particle-flower-flow.png`,
`particle-spinning-rings.png` and `particle-bloom-current.png` in the Linux
mirror's `particlefxlib/run/screenshots`. It verifies expiry, a finite five-preset
tour, scoped Stop, immutable builder snapshots, Decreased/Minimal, range admission,
concurrent cap and frozen vertical motion, then logs `MAGIC LINES QA PASS` and
exits. Inspect each distinct capture once. Use the wrapper's `close` after testing.

For a focused reference-image check, replace the scene with
`-PparticleShowcaseScene=reference-vortex`. It captures
`particle-reference-vortex-menu.png` and `particle-reference-vortex.png`, checks
the fluid material, expiry, local Blur/Pixel, immutable snapshots, Decreased/Minimal,
range, frozen lifetime and scoped Stop, then logs `REFERENCE VORTEX QA PASS`.
