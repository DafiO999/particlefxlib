# Development

Java 21, Minecraft 1.21.1, NeoForge 21.1.256. The included Gradle wrapper builds
this directory independently. No Witchcraft classes or assets are required.

```powershell
.\gradlew.bat build
.\gradlew.bat publishToMavenLocal
```

The normal JAR and sources JAR go into `build/libs/`. Publishing uses
`dev.particlefxlib:particlefxlib:0.1.1`. No public Maven repository
is configured. Code, examples and original library assets are licensed under MIT
by BuildWithoutReason; see `../LICENSE`.

## Layout

| Path under `src/` | Purpose |
| --- | --- |
| `main/java/.../api/animation` | Effect definitions, presets and deterministic math |
| `main/java/.../api/style` | Immutable orb and trail settings |
| `main/java/.../api/client` | Public spawning, playback and advanced rendering APIs |
| `main/java/.../internal/client/animation` | Scene scheduling and native particle adapters |
| `main/resources/assets/particlefxlib` | Particle descriptions, textures and shaders |
| `test/java` | Tests without a running Minecraft client |
| `qa/java` | Opt-in native gallery; excluded from normal artifacts |
| `../examples/src/main/java` | Reusable animations; compiled into the main mod and bundled as readable source |
| `showcase/java` | Opt-in observatory/screenshot fixture in a separate source set |
| `jarConsumer/java` | Compile-only consumer that uses the binary JAR without library sources |

Keep game logic and networking in the consuming mod. Public API packages are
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

The release capture fixture is a separate `showcase` source set, activated in development
runs with `-PparticleShowcase=true`. Follow `../examples/README.md` to reproduce the
three actual in-game captures. The main JAR includes reusable example classes and
their readable Java files, while excluding capture/QA classes even when that
development flag is enabled. `verifyRelease` checks this boundary.
