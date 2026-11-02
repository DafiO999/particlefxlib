# Development

Java 21, Minecraft 1.21.1, NeoForge 21.1.256. The included Gradle wrapper builds
this directory independently. No Witchcraft classes or assets are required.

```powershell
.\gradlew.bat build
.\gradlew.bat publishToMavenLocal
```

The normal JAR and sources JAR go into `build/libs/`. Publishing uses
`dev.particlefxlib:particlefxlib:0.1.4`. No public Maven repository
is configured. Code, examples and original library assets are licensed under MIT
by BuildWithoutReason; see `../LICENSE`.

## Layout

| Path under `src/` | Purpose |
| --- | --- |
| `main/java/.../api/animation` | Effect definitions, presets and deterministic math |
| `main/java/.../api/style` | Immutable orb and trail settings |
| `main/java/.../api/client` | Public spawning, emitters, playback and advanced rendering APIs |
| `main/java/.../api/network` | Common-side registered effects and server playback helpers |
| `main/java/.../internal/client/animation` | Scene scheduling and native particle adapters |
| `main/resources/assets/particlefxlib` | Particle descriptions, textures and shaders |
| `test/java` | Tests without a running Minecraft client |
| `qa/java` | Opt-in native gallery; excluded from normal artifacts |
| `../examples/src/main/java` | Reusable animations; compiled into the main mod and bundled as readable source |
| `showcase/java` | Opt-in observatory/screenshot fixture in a separate source set |
| `jarConsumer/java` | Compile-only consumer that uses the binary JAR without library sources |

Keep game logic and effect registration in the consuming mod. Optional networking
helpers send registered cosmetic effects; see [networking](networking.md). Public API packages are
supported entry points; `internal` classes may change. Appearance changes should
not affect `OrbMotion`, physics, phase timing or the existing default materials.

## Verification

Unit tests cover physics, interpolation, teleports, preset expiry, immutable
editing and motion equivalence across styles. In the parent Witchcraft workspace,
`build` also checks the consuming mod and both JARs for separation.

Graphical tests on this workspace must use the parent's isolated WSL2/Xvfb wrapper:

```powershell
..\tools\minecraft-qa.ps1 start
..\tools\minecraft-qa.ps1 launch -ArgumentList @('runClient','-p','particlefxlib','-PparticleLibraryQa=true')
# Wait for PARTICLE LIBRARY QA PASS in ../.minecraft-qa/client.log.
..\tools\minecraft-qa.ps1 close
```

The gallery creates a disposable world and exits automatically. Its screenshot
is `particlefxlib/run/screenshots/particle-library-gallery.png` inside the Linux mirror.
It checks materials, trails, preset expiry, Reduced/Minimal settings, duplicate
scenes and cancellation. The mirror path is available from the wrapper's `status`
command. Inspect the screenshot to verify appearance. See the parent's
`docs/minecraft-graphical-testing.md` for the display setup.

The flag adds `src/qa/java` only for that development run. Build distributable
artifacts without `-PparticleLibraryQa=true`.

To check only colored mist clouds, rising smoke and radial splashes, add
`-PparticleLibraryQaScene=mist` to that launch. The fixture captures
`particlefxlib/run/screenshots/particle-mist-gallery.png`, exercises Reduced/Minimal,
distance culling, overload admission to the shared 256-orb budget and complete
expiry, then logs `PARTICLE MIST QA PASS` and exits. Inspect that capture once.

For adjustable material sharpness, use `-PparticleLibraryQaScene=sharpness`.
Its `particle-sharpness-gallery.png` compares sharpness `0.5`, `1` and `3` in
top/middle/bottom rows. Columns show flowing orbs, glow, ring, spark, mist, a
moving orb/wake, and casting materials with a custom path. The fixture also
checks a live engine-wide multiplier in both shaders, effect expiry and original
lifetime preservation, restores engine sharpness `1`, and logs
`PARTICLE SHARPNESS QA PASS` before exiting.

Use `-PparticleLibraryQaScene=commands` for a short menu smoke test. The sole
`/particlefx` command opens the debug menu without operator permission; animation
commands have moved into buttons. The fixture checks the deferred opener,
default comparison and owned Stop, captures `particle-debug-menu.png`, and logs
`PARTICLE COMMAND QA PASS` before exiting.

The 12-theme/36-variant catalogue has a focused capture run:
`-PparticleShowcase=true -PparticleShowcaseScene=gallery`. Follow
[the catalogue's verification guide](showcase-catalog.md#rendered-verification).

For the nine simple-particle presets and their 3 x 3 comparisons, use
`-PparticleShowcase=true -PparticleShowcaseScene=simple`. Follow
[the simple-particle verification guide](simple-particles.md#verification).

For the experimental wavy ribbons, use `-PparticleShowcase=true
-PparticleShowcaseScene=magic-lines`. See [magic-line verification](magic-lines.md#verification).

Use `-PparticleLibraryQa=true -PparticleLibraryQaScene=mist-options` for the new
configurable cloud builder. It verifies sizes, shape, profiles, deterministic
layout reuse, immutable snapshots, expiry, Reduced/Minimal behavior, range and
the native cap; inspect its `particle-mist-options.png` once. Success logs
`MIST OPTIONS QA PASS`. See [the API guide](mist-clouds.md).

The release capture fixture is a separate `showcase` source set, activated in development
runs with `-PparticleShowcase=true`. Follow `../examples/README.md` to reproduce the
three actual in-game captures. The main JAR includes reusable example classes and
their readable Java files, while excluding capture/QA classes even when that
development flag is enabled. `verifyRelease` checks this boundary.

For the appearance-preserving optimization checks and repeatable allocation/GPU
microbenchmarks, see [the performance notes](performance.md).
