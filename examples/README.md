# Animation examples

Original examples by BuildWithoutReason, MIT licensed. These use only public
ParticleFXLib APIs. They do not depend on Witchcraft or add gameplay.

**Experimental > Reference Vortex** is available as
`Particles.magicLines().referenceVortex().spawn(center)`: a broad cyan loop,
fluid rising current, detached wisps and sparks.

**Experimental** also includes **Flower Flow**, **Spinning Rings**, **Bloom & Current**
and the original **Wavy magic lines**. Try
`Particles.magicLines().bloomCurrent().spawn(center)` for the flower, trailing
current and rotating rings together. See [options and examples](../docs/magic-lines.md).

The [capability catalogue](../docs/showcase-catalog.md) contains 12 themes with
adjustable blur and pixelization. Use `/particlefx` or
assign the debug menu key in Controls (unassigned by default) to open the
vanilla-style menu. Choose an animation, adjust **Blur** (0.25–4; default 1) and
**Pixel** (0–4; default 0), then press **Play** or **Play All**.
`ShowcaseCatalog` provides deterministic definitions and `ShowcasePlayer` provides
callable play/compare/tour handles. The earlier examples below remain available.

The menu's separate **Simple Particles** category contains nine presets, each
with three size/color rows using those same sliders. Call
`ShowcasePlayer.compareSimple(SimpleParticleCatalog.Variant.FLOWING, center)` to
reuse the equal-motion 3 x 3 Soft / Original / Sharp comparison from code.
See the [simple-particle guide](../docs/simple-particles.md).

For reusable cloud, fog and smoke settings, start with
`Particles.cloud().size(2.4).count(16).color(0xBDA0E0).spawn(center)`.
The [mist guide](../docs/mist-clouds.md) separates whole-cloud size from puff size
and covers growth, fades, density, shape and motion.

| Example | API / technique |
| --- | --- |
| `ShowcaseEffects.CELESTIAL_ENGINE` | Three tilted orbital layers, a spring-driven satellite group and styled wakes |
| `AuroraHelix.spawn(center)` | A moving triple helix, gradient color and custom continuous trails |
| `ShowcaseEffects.STELLAR_BLOOM` + `StellarBloom.emit` | Gathering core followed by native multicolor sparks and an expanding ring |
| `SharpnessBloom.spawn(center)` | Soft mist, crisp sparks and teal beads that sweep sharpness from 0.5 to 3.5 and back |

These earlier examples remain callable through their APIs below. For interactive
previews, the debug menu supplies twelve themes with adjustable blur and pixelization
for each. Its **Stop** button cancels only the menu's preview.
See the main README's [menu guide](../README.md#debug-menu).

Call these from **client-only code on Minecraft's client thread**:

```java
OrbAnimationEngine.play(ShowcaseEffects.CELESTIAL_ENGINE, center);
// In a later scene:
var aurora = AuroraHelix.spawn(center);
aurora.close(); // Cancels this example only; it otherwise expires naturally.
OrbAnimationEngine.play(ShowcaseEffects.STELLAR_BLOOM, center);
// Once its timeline reaches phase("burst").start() (65 ticks after play):
StellarBloom.emit(center);

// A seven-second animation; soft and sharp materials coexist without changing engine settings.
var bloom = SharpnessBloom.spawn(center);
bloom.close(); // Optional early cancellation; normally let it expire after 140 ticks.
```

The timed effects are immutable definitions; copy/recolor/edit them with the
library builders. Supply a scene UUID, server start tick and PlaybackPolicy when
your own mod needs synchronized playback and shared budget admission. The custom
helix respects native Minimal/Reduced settings, distance culling and the native
orb group cap; its handle removes only particles it owns.

The bloom combines two public APIs: the timed gathering composition and a one-shot
builder emitter at its burst boundary. Drive that boundary from your client tick
or scene scheduler, once per scene. Builder-emitted sparks expire through the
native engine and keep their authored colors; generic animated SPARK layers use
the library's pearl-white release treatment.

The **main mod JAR includes these examples as compiled, callable classes** in
`dev.particlefxlib.examples`. It also contains this guide and the readable
Java files under `examples/`, so uploading only the main JAR preserves the code.
You can import and call them with the normal binary library dependency.

The sources JAR and `examplesZip` are optional convenience downloads. The capture
fixture is in `src/showcase/java`, separate from the reusable examples, and is
excluded from the mod JAR. Optional source downloads include that fixture under
`capture-fixture/` for reproducibility. `compileShowcaseJava` compiles it as part
of `check`; `compileJarConsumerJava` proves a separate consumer can compile against
the main JAR without the library's class directories or sources JAR.

## Reproduce the screenshots

From the parent Witchcraft workspace, use only its isolated display wrapper:

```powershell
.\tools\minecraft-qa.ps1 start
.\tools\minecraft-qa.ps1 launch -ArgumentList @('runClient','-p','particlefxlib','-PparticleShowcase=true')
```

The fixture creates a disposable observatory world, runs all three animations,
captures each composition once, checks for rendering/expiry, then exits. To repeat
one affected scene, add `-PparticleShowcaseScene=celestial`, `aurora`, or `bloom`.
Captures are in `particlefxlib/run/screenshots/` inside the Linux mirror.
Release-ready copies are saved under `curseforge/screenshots/` in the source project.

## Sharpness Bloom GIF

![Sharpness Bloom captured in Minecraft](../docs/media/sharpness-bloom.gif)

`SharpnessBloom` submits 65 native particles (33 on Decreased; none on Minimal or
beyond 32 blocks). Shared immutable styles animate the teal bead/wake sharpness
`0.5 → 3.5 → 0.5`; golden sparks stay at `3.25`, pink rings at `2.5`, and mist at
`0.55`. It changes no global appearance setting and creates no extra particles
while running. The native engine keeps its shared 256-particle cap.

Capture the example with the parent's isolated display wrapper:

```powershell
..\tools\minecraft-qa.ps1 start
..\tools\minecraft-qa.ps1 launch -ArgumentList @('runClient','-p','particlefxlib','-PparticleShowcase=true','-PparticleShowcaseScene=sharpness')
```

The fixture records 80 real 1280×720 frames at two-tick intervals (10 fps), plus
`04-sharpness-bloom.png`, checks rendering, expiry, density and culling, then logs
`SHARPNESS BLOOM PASS` and exits. The resulting GIF lasts eight seconds, including
quiet lead-in/out frames. From the library folder, encode the mirror's captures
with Python and Pillow:

```powershell
python tools/create-sharpness-gif.py '<mirror>/particlefxlib/run/screenshots' docs/media/sharpness-bloom.gif
```

`minecraft-qa.ps1 status` reports the mirror path. The encoder preserves the
rendered scene, crops around the complete bloom/arch, resizes to 800×600,
uses one shared palette to prevent flicker,
and verifies the GIF's duration and frame count. It can also create a QA contact
sheet with `--contact-sheet build/previews/sharpness-bloom-contact.png`.
