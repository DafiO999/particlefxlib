# Animation examples

Original examples by BuildWithoutReason, MIT licensed. These use only public
ParticleFXLib APIs. They do not depend on Witchcraft or add gameplay.

**Experimental > Reference Vortex** is a rising braid of cyan ribbons, wisps and
sparks. Spawn it with `Particles.magicLines().referenceVortex().spawn(center)`.

**Experimental** also includes **Flower Flow**, **Spinning Rings**, **Bloom & Current**
and the original **Wavy magic lines**. Try
`Particles.magicLines().bloomCurrent().spawn(center)` for the flower, trailing
current and rotating rings together. See [options and examples](../docs/magic-lines.md).

The [capability catalogue](../docs/showcase-catalog.md) contains 12 themes.
Use `/particlefx` or assign the debug menu key in Controls to open the menu.
**Play** starts one authored preview, **Play All** tours the category, and
**Stop** cancels the menu's preview.

**Simple Particles** contains nine presets, each with three size and color
samples. Reuse one from code with
`ShowcasePlayer.playSimple(SimpleParticleCatalog.Variant.FLOWING, center)`.
See the [simple-particle guide](../docs/simple-particles.md).

**Sprites → Attack Demos** includes four finite attack visuals. Call
`SpriteAttacks.play(SpriteAttacks.Attack.CINDER_FAN, origin, impact)` to reuse
one in your mod. See the [attack demo guide](../docs/simple-particles.md#sprite-attacks).

For reusable cloud, fog and smoke settings, start with
`Particles.cloud().size(2.4).count(16).color(0xBDA0E0).spawn(center)`.
The [mist guide](../docs/mist-clouds.md) separates whole-cloud size from puff size
and covers growth, fades, density, shape and motion.

| Example | API / technique |
| --- | --- |
| `ShowcaseEffects.CELESTIAL_ENGINE` | Three tilted orbital layers, a spring-driven satellite group and styled wakes |
| `AuroraHelix.spawn(center)` | A moving triple helix, gradient color and custom continuous trails |
| `ShowcaseEffects.STELLAR_BLOOM` + `StellarBloom.emit` | Gathering core followed by native multicolor sparks and an expanding ring |
| `SharpnessBloom.spawn(center)` | Layered mist, forked sparks and orbiting beads with banded wakes |

Call these from **client-only code on Minecraft's client thread**:

```java
OrbAnimationEngine.play(ShowcaseEffects.CELESTIAL_ENGINE, center);
// In a later scene:
var aurora = AuroraHelix.spawn(center);
aurora.close(); // Cancels this example only; it otherwise expires naturally.
OrbAnimationEngine.play(ShowcaseEffects.STELLAR_BLOOM, center);
// Once its timeline reaches phase("burst").start() (65 ticks after play):
StellarBloom.emit(center);

// A seven-second animation of mist, sparks and drifting beads.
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

`SharpnessBloom` submits 65 native particles, or 33 on Decreased.
The composition uses the authored art for glow, spark, mist and ring.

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
