# Animation examples

Original examples by BuildWithoutReason, MIT licensed. These use only public
ParticleFXLib APIs. They do not depend on Witchcraft or add gameplay.

| Example | API / technique |
| --- | --- |
| `ShowcaseEffects.CELESTIAL_ENGINE` | Three tilted orbital layers, a spring-driven satellite group and styled wakes |
| `AuroraHelix.spawn(center)` | A moving triple helix, gradient color and custom continuous trails |
| `ShowcaseEffects.STELLAR_BLOOM` + `StellarBloom.emit` | Gathering core followed by native multicolor sparks and an expanding ring |

Call these from **client-only code on Minecraft's client thread**:

```java
OrbAnimationEngine.play(ShowcaseEffects.CELESTIAL_ENGINE, center);
// In a later scene:
var aurora = AuroraHelix.spawn(center);
aurora.close(); // Cancels this example only; it otherwise expires naturally.
OrbAnimationEngine.play(ShowcaseEffects.STELLAR_BLOOM, center);
// Once its timeline reaches phase("burst").start() (65 ticks after play):
StellarBloom.emit(center);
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
